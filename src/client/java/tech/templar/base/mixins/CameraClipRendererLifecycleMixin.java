package tech.templar.base.mixins;

import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.render.AnimatedShaderCache;

@Mixin(RenderSystem.class)
public abstract class CameraClipRendererLifecycleMixin {
   @Inject(method = "shutdownRenderer", at = @At("HEAD"))
   private static void templar$closeClipUniforms(CallbackInfo ci) {
      AnimatedShaderCache.close();
   }
}
