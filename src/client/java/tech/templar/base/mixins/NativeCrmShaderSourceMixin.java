package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.systems.GpuDevice;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.util.render.Animated;
import tech.templar.render.AnimatedShaderCache;
import tech.templar.render.ShaderDeclarations;
import tech.templar.util.render.Program;

@Mixin(ShaderManager.class)
public abstract class NativeCrmShaderSourceMixin {
   @WrapOperation(method = "apply", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/GpuDevice;clearPipelineCache()V"))
   private void templar$submitBeforeShaderReload(GpuDevice device, Operation<Void> original) {
      if ("Vulkan".equalsIgnoreCase(device.getDeviceInfo().backendName())) {
         device.createCommandEncoder().submit();
      }

      original.call(new Object[]{device});
   }

   @Inject(method = "getShader", at = @At("HEAD"), cancellable = true)
   private void templar$nativeCrmShader(Identifier id, ShaderType type, CallbackInfoReturnable<String> cir) {
      Animated animated = AnimatedShaderCache.shader(id);
      if (animated != null) {
         String source = ((ShaderManager)(Object)this).getShader(animated.original(), type);
         cir.setReturnValue(type == ShaderType.VERTEX ? ShaderDeclarations.vertex(source, animated.space()) : ShaderDeclarations.fragment(source, animated.space()));
      } else {
         String source = Program.shaderSource(id, type);
         if (source != null) {
            cir.setReturnValue(source);
         }
      }
   }
}
