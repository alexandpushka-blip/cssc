package tech.templar.base.mixins;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderPipeline.class)
public abstract class RenderPipelineMixin {
   @Shadow
   public abstract Identifier getLocation();

   @Inject(method = "getShaderDefines", at = @At("RETURN"), cancellable = true)
   private void templar$depthConvention(CallbackInfoReturnable<ShaderDefines> cir) {
      GpuDevice device = RenderSystem.tryGetDevice();
      if (device != null && "templar".equals(this.getLocation().getNamespace())) {
         cir.setReturnValue(
            ((ShaderDefines)cir.getReturnValue())
               .withOverrides(ShaderDefines.builder().define("TEMPLAR_Z_ZERO_TO_ONE", device.getDeviceInfo().isZZeroToOne() ? 1 : 0).build())
         );
      }
   }
}
