package tech.templar.base.util.mods.hmi.mixin.player;

import net.minecraft.client.player.LocalPlayer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.render.HandRenderOverrides;
import tech.templar.util.script.HmiPackManager;

@Environment(EnvType.CLIENT)
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements tech.templar.util.system.Mixin {
   private boolean interactOffhand = false;
   private boolean interactMainHand = false;
   private boolean blockBreaking = false;
   @Unique
   private int offHandSwingTicks;
   @Unique
   private boolean offHandSwinging;
   @Unique
   public float offHandSwingProgress;
   @Unique
   public float lastOffHandSwingProgress;
   @Unique
   private int mainHandSwingTicks;
   @Unique
   private boolean mainHandSwinging;
   @Unique
   public float mainHandSwingProgress;
   @Unique
   public float lastMainHandSwingProgress;
   private int mainSwingCount = 0;
   @Unique
   private boolean swingMHand = false;
   @Unique
   private boolean swingOHand = false;
   @Unique
   private boolean hmi$preparedAttack;

   @Shadow
   protected abstract int getCurrentSwingDuration();

   @Shadow
   public abstract ItemStack getMainHandItem();

   @Shadow
   public abstract ItemStack getOffhandItem();

   @Override
   public int hmi$getSwingCount() {
      return this.mainSwingCount;
   }

   @Override
   public void hmi$resetOffHandSwing(boolean interact) {
      this.offHandSwingTicks = 0;
      this.offHandSwinging = true;
      this.swingOHand = !this.swingOHand;
      this.interactOffhand = interact;
   }

   @Override
   public void hmi$prepareAttackSwing() {
      this.hmi$preparedAttack = false;
      this.hmi$resetMainHandSwing(false);
      this.hmi$preparedAttack = true;
   }

   @Override
   public void hmi$resetMainHandSwing(boolean interact) {
      if (this.hmi$preparedAttack && !interact) {
         this.hmi$preparedAttack = false;
      } else {
         this.mainHandSwingTicks = 0;
         this.mainHandSwinging = true;
         this.swingMHand = !this.swingMHand;
         this.mainSwingCount++;
         this.interactMainHand = interact;
         this.blockBreaking = Minecraft.getInstance().gameMode != null && Minecraft.getInstance().gameMode.isDestroying();
      }
   }

   @Override
   public float hmi$getMainHandSwingProgress(float tickDelta) {
      float f = this.mainHandSwingProgress - this.lastMainHandSwingProgress;
      if (f < 0.0F) {
         f++;
      }

      return this.lastMainHandSwingProgress + f * tickDelta;
   }

   @Override
   public float hmi$getOffHandSwingProgress(float tickDelta) {
      float f = this.offHandSwingProgress - this.lastOffHandSwingProgress;
      if (f < 0.0F) {
         f++;
      }

      return this.lastOffHandSwingProgress + f * tickDelta;
   }

   @Override
   public boolean hmi$getMInteract() {
      return this.interactMainHand;
   }

   @Override
   public boolean hmi$getOInteract() {
      return this.interactOffhand;
   }

   @Override
   public boolean hmi$getBlockBreak() {
      return this.blockBreaking;
   }

   @Override
   public boolean hmi$getMHandEvent() {
      return this.swingMHand;
   }

   @Override
   public boolean hmi$getOHandEvent() {
      return this.swingOHand;
   }

   @Inject(method = "baseTick", at = @At("HEAD"))
   private void tick(CallbackInfo ci) {
      if (HmiPackManager.active() && ((LocalPlayer)(Object)this) == Minecraft.getInstance().player) {
         this.hmi$preparedAttack = false;
         this.lastOffHandSwingProgress = this.offHandSwingProgress;
         this.lastMainHandSwingProgress = this.mainHandSwingProgress;
         int i = HandRenderOverrides.itemSwingSpeed.getOrDefault(this.getMainHandItem().getItem().toString(), 10);
         if (this.mainHandSwinging) {
            this.mainHandSwingTicks++;
            if (this.mainHandSwingTicks >= i) {
               this.mainHandSwingTicks = 0;
               this.mainHandSwinging = false;
            }
         } else {
            if (this.interactMainHand) {
               this.interactMainHand = false;
            }

            if (this.blockBreaking) {
               this.blockBreaking = false;
            }

            this.mainHandSwingTicks = 0;
         }

         this.mainHandSwingProgress = (float)this.mainHandSwingTicks / Math.max(1, i);
         int i2 = HandRenderOverrides.itemSwingSpeed.getOrDefault(this.getOffhandItem().getItem().toString(), 10);
         if (this.offHandSwinging) {
            this.offHandSwingTicks++;
            if (this.offHandSwingTicks >= i2) {
               this.offHandSwingTicks = 0;
               this.offHandSwinging = false;
            }
         } else {
            if (this.interactOffhand) {
               this.interactOffhand = false;
            }

            this.offHandSwingTicks = 0;
         }

         this.offHandSwingProgress = (float)this.offHandSwingTicks / Math.max(1, i2);
      }
   }

   @Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Z)V", at = @At("HEAD"))
   private void onSwingHand(InteractionHand hand, boolean fromServerPlayer, CallbackInfo ci) {
      if (HmiPackManager.active() && ((LocalPlayer)(Object)this) == Minecraft.getInstance().player) {
         if (hand == InteractionHand.OFF_HAND) {
            int duration = HandRenderOverrides.itemSwingSpeed.getOrDefault(this.getOffhandItem().getItem().toString(), 10);
            if (!this.offHandSwinging || this.offHandSwingTicks >= Math.max(1, duration / 2)) {
               this.offHandSwingTicks = -1;
               this.offHandSwinging = true;
            }
         } else {
            if (this.hmi$preparedAttack) {
               this.hmi$preparedAttack = false;
               return;
            }

            int duration = HandRenderOverrides.itemSwingSpeed.getOrDefault(this.getMainHandItem().getItem().toString(), 10);
            if (!this.mainHandSwinging || this.mainHandSwingTicks >= Math.max(1, duration / 2)) {
               this.mainHandSwingTicks = -1;
               this.mainHandSwinging = true;
               this.swingMHand = !this.swingMHand;
               this.mainSwingCount++;
               this.interactMainHand = false;
               if (Minecraft.getInstance().gameMode.isDestroying()) {
                  this.blockBreaking = true;
               }
            }
         }
      }
   }
}
