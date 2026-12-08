package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Set;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.gui.render.DynamicAtlasAllocator.SlotState;
import net.minecraft.client.gui.render.GuiItemAtlas.SlotView;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.render.GlyphBatchScope;
import tech.templar.util.render.AnimationSlotBudget;
import tech.templar.util.render.ItemAnimationRetainer;
import tech.templar.render.ItemRenderQueue;
import tech.templar.render.FontGenerationUtil;
import tech.templar.render.AtlasIndex;
import tech.templar.util.cache.Recent;

@Mixin(GuiItemAtlas.class)
public abstract class GuiItemAtlasOptimizationMixin implements Recent {
   @Shadow
   @Final
   private GpuTexture texture;
   @Shadow
   @Final
   private GpuTexture depthTexture;
   @Shadow
   @Final
   private GpuTextureView textureView;
   @Shadow
   @Final
   private GpuTextureView depthTextureView;
   @Shadow
   @Final
   private int textureSize;
   @Shadow
   @Final
   private int slotTextureSize;
   @Shadow
   @Final
   private PoseStack poseStack;
   @Shadow
   @Final
   private Projection projection;
   @Shadow
   @Final
   private ProjectionMatrixBuffer projectionMatrixBuffer;
   @Shadow
   @Final
   private SubmitNodeStorage submitNodeStorage;
   @Shadow
   @Final
   private FeatureRenderDispatcher featureRenderDispatcher;
   @Unique
   private ItemRenderQueue templar$itemBatch;
   @Unique
   private final AtlasIndex<SlotView> templar$frameSlots = new AtlasIndex<>();

   @ModifyExpressionValue(
      method = "getOrUpdate",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/TrackingItemStackRenderState;isAnimated()Z")
   )
   private boolean templar$retainAnimationSlot(boolean animated, @Local(argsOnly = true) TrackingItemStackRenderState state) {
      return animated && (!AnimationSlotBudget.retainsAnimatedSlots() || !ItemAnimationRetainer.canRetainAnimation(state));
   }

   @ModifyExpressionValue(
      method = "getOrUpdate",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/render/DynamicAtlasAllocator$Slot;state()Lnet/minecraft/client/gui/render/DynamicAtlasAllocator$SlotState;"
      )
   )
   private SlotState templar$refreshRetainedAnimation(SlotState slot, @Local(argsOnly = true) TrackingItemStackRenderState state) {
      return slot == SlotState.READY
            && AnimationSlotBudget.retainsAnimatedSlots()
            && AnimationSlotBudget.shouldRefresh()
            && state.isAnimated()
            && ItemAnimationRetainer.canRetainAnimation(state)
         ? SlotState.STALE
         : slot;
   }

   @Inject(method = "drawToSlot", at = @At("HEAD"), cancellable = true)
   private void templar$batchAtlasDraw(int x, int y, boolean clear, ItemStackRenderState state, CallbackInfo ci) {
      if (GlyphBatchScope.active()) {
         if (this.templar$itemBatch == null) {
            this.templar$itemBatch = new ItemRenderQueue(
               this.texture,
               this.depthTexture,
               this.textureView,
               this.depthTextureView,
               this.textureSize,
               this.slotTextureSize,
               this.poseStack,
               this.projection,
               this.projectionMatrixBuffer,
               this.submitNodeStorage,
               this.featureRenderDispatcher
            );
         }

         if (this.templar$itemBatch.enqueue(x, y, clear, state)) {
            GlyphBatchScope.register(this);
            ci.cancel();
         }
      } else {
         this.templar$flushItemBatch();
      }
   }

   @Override
   public void templar$flushItemBatch() {
      if (this.templar$itemBatch != null) {
         this.templar$itemBatch.flush();
      }
   }

   @WrapMethod(method = "getOrUpdate")
   private SlotView templar$oncePerModelPerFrame(TrackingItemStackRenderState state, Operation<SlotView> original) {
      if (FontGenerationUtil.ENABLED && state.getClass() == TrackingItemStackRenderState.class) {
         Object key = state.getModelIdentity();
         SlotView hit = this.templar$frameSlots.find(key);
         if (hit != null) {
            return hit;
         }

         SlotView result = (SlotView)original.call(new Object[]{state});
         this.templar$frameSlots.remember(key, result);
         return result;
      } else {
         return (SlotView)original.call(new Object[]{state});
      }
   }

   @Inject(method = "tryPrepareFor", at = @At("HEAD"))
   private void templar$newAtlasLayout(Set<Object> identities, CallbackInfoReturnable<Boolean> ci) {
      this.templar$flushItemBatch();
      this.templar$frameSlots.clear();
   }

   @Inject(method = {"endFrame", "close"}, at = @At("HEAD"))
   private void templar$clearFrameSlots(CallbackInfo ci) {
      this.templar$flushItemBatch();
      this.templar$frameSlots.clear();
   }
}
