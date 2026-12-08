package tech.templar.base.util.mods.hmi.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.util.script.HmiPackManager;

@Mixin(ItemInHandRenderer.class)
public class HandSelectionMixin {
   @ModifyExpressionValue(
      method = "submitHandsWithItems",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer$HandRenderSelection;renderMainHand:Z")
   )
   private boolean hmi$mainHand(boolean original) {
      return HmiPackManager.active() || original;
   }

   @ModifyExpressionValue(
      method = "submitHandsWithItems",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer$HandRenderSelection;renderOffHand:Z")
   )
   private boolean hmi$offHand(boolean original) {
      return HmiPackManager.active() || original;
   }
}
