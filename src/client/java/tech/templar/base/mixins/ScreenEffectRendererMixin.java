package tech.templar.base.mixins;

import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.features.module.visuals.Ambience;
import tech.templar.features.module.visuals.Removals;

@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
   @Shadow private ItemStack itemActivationItem;
   @Shadow public abstract void resetItemActivation();

   @Inject(
      method = "displayItemActivation(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/util/RandomSource;)V",
      at = @At("HEAD"), cancellable = true
   )
   private void templar$removeTotemActivation(ItemStack stack, net.minecraft.util.RandomSource random, CallbackInfo ci) {
      if (stack.is(Items.TOTEM_OF_UNDYING) && Removals.shouldRemoveTotemPop("overlay.start")) {
         this.resetItemActivation();
         ci.cancel();
      }
   }

   // Also stop an animation that was already playing when the option was enabled.
   @Inject(
      method = "renderItemActivationAnimation(Lcom/mojang/blaze3d/vertex/PoseStack;FLnet/minecraft/client/renderer/SubmitNodeCollector;)V",
      at = @At("HEAD"), cancellable = true
   )
   private void templar$removeRunningTotemActivation(CallbackInfo ci) {
      if (this.itemActivationItem != null && this.itemActivationItem.is(Items.TOTEM_OF_UNDYING)
         && Removals.shouldRemoveTotemPop("overlay.render")) {
         this.resetItemActivation();
         ci.cancel();
      }
   }

   @Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
   private static void templar$removeFireOverlay(CallbackInfo ci) {
      if (Removals.active(Removals.FIRE)) {
         ci.cancel();
      }
   }

   @Inject(method = "submitWater", at = @At("HEAD"), cancellable = true)
   private static void templar$removeWaterOverlay(CallbackInfo ci) {
       if (Removals.active(Removals.WATER) || Ambience.weather() == Ambience.Weather.OCEAN) {
         ci.cancel();
      }
   }

   @Inject(method = "submitBlockSprite", at = @At("HEAD"), cancellable = true)
   private static void templar$removeBlockOverlay(CallbackInfo ci) {
      if (Removals.active(Removals.BLOCK_VISION)) {
         ci.cancel();
      }
   }
}
