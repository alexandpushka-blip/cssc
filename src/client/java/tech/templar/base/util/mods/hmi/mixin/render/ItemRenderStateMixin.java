package tech.templar.base.util.mods.hmi.mixin.render;

import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.util.script.HmiUseTracker;
import tech.templar.render.HeldItemBatch;
import tech.templar.util.render.HasPendingUtil;

@Mixin(FeatureRenderDispatcher.class)
public class ItemRenderStateMixin {
   @Inject(method = "renderAllFeatures", at = @At("TAIL"))
   private void tester(SubmitNodeStorage submitNodeStorage, CallbackInfo ci) {
      HasPendingUtil.clear();
      HmiUseTracker.clear();
      HeldItemBatch.clear();
   }
}
