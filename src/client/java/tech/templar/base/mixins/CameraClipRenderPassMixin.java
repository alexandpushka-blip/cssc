package tech.templar.base.mixins;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.render.AnimatedShaderCache;

@Mixin(RenderPass.class)
public abstract class CameraClipRenderPassMixin {
   @ModifyVariable(method = "setPipeline", at = @At("HEAD"), argsOnly = true)
   private RenderPipeline templar$animatedClipPipeline(RenderPipeline pipeline) {
      return AnimatedShaderCache.substitute(pipeline);
   }

   @Inject(method = "setPipeline", at = @At("TAIL"))
   private void templar$clipAnimationUniform(RenderPipeline pipeline, CallbackInfo ci) {
      if (AnimatedShaderCache.isAnimated(pipeline)) {
         AnimatedShaderCache.bind((RenderPass)(Object)this);
      }
   }
}
