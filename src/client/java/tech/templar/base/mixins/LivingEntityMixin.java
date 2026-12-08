package tech.templar.base.mixins;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import org.spongepowered.asm.mixin.Mixin;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.base.event.JumpEvent;
import tech.templar.base.event.EntityTravelEvent;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Travel;
import tech.templar.features.module.player.NoPush;
import tech.templar.features.module.combat.KillAura;

@Mixin(value = LivingEntity.class, priority = 1100)
public class LivingEntityMixin {
   @ModifyExpressionValue(method = "jumpFromGround", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/world/entity/LivingEntity;getYRot()F"))
   private float templar$jumpCorrectionYaw(float original) {
      return (Object)this == Minecraft.getInstance().player ? KillAura.movementYaw(original) : original;
   }

   @Inject(method = "travelInAir", at = @At("HEAD"))
   private void templar$travelInAir(Vec3 input, CallbackInfo ci) {
      new EntityTravelEvent((LivingEntity)(Object)this, input).post();
   }

   @Inject(method = "updateFallFlyingMovement", at = @At("RETURN"), cancellable = true)
   private void onsetvelocity(Vec3 movement, CallbackInfoReturnable<Vec3> cir) {
      Travel event = new Travel((LivingEntity)(Object)this, (Vec3)cir.getReturnValue());
      EventBus.post(event);
      Vec3 velocity = event.getOldVelocity();
      cir.setReturnValue(velocity);
   }

   @Inject(method = "jumpFromGround", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V"))
   private void onJump(CallbackInfo ci) {
      LivingEntity me = (LivingEntity)(Object)this;
      if (me == Minecraft.getInstance().player) {
         JumpEvent event = new JumpEvent();
         EventBus.post(event);
      }
   }

   @Inject(method = "doPush", at = @At("HEAD"), cancellable = true)
   private void templar$noPushPlayers(Entity entity, CallbackInfo ci) {
      NoPush noPush = Templar.getInstance().getModuleManager().find(NoPush.class);
      if (noPush != null && noPush.isEnabled() && noPush.getObjects().isEnabled("Игроки")) {
         ci.cancel();
      }
   }

}
