package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.util.render.ItemLayerDeferrer;

@Mixin(ItemStackRenderState.class)
public abstract class LazyItemLayerOptimizationMixin {
   @Shadow
   private LayerRenderState[] layers;

   @WrapOperation(method = "<init>", at = @At(value = "NEW", target = "net/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState"))
   private LayerRenderState templar$deferEmptyLayer(ItemStackRenderState owner, Operation<LayerRenderState> original) {
      return ItemLayerDeferrer.defer(owner) ? null : (LayerRenderState)original.call(new Object[]{owner});
   }

   @Inject(method = "ensureCapacity", at = @At("HEAD"))
   private void templar$materializeLayerBeforeReserve(int additionalLayers, CallbackInfo ci) {
      ItemLayerDeferrer.ensureFirst((ItemStackRenderState)(Object)this, this.layers);
   }

   @Inject(method = "firstLayer", at = @At("HEAD"))
   private void templar$materializeLayerBeforeRead(CallbackInfoReturnable<LayerRenderState> ci) {
      ItemLayerDeferrer.ensureFirst((ItemStackRenderState)(Object)this, this.layers);
   }
}
