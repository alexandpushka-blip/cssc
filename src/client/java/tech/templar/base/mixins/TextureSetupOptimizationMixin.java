package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.gui.render.TextureSetup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.util.cache.ThreadCaches;
import tech.templar.render.FontGenerationUtil;

@Mixin(TextureSetup.class)
public abstract class TextureSetupOptimizationMixin {
   @WrapOperation(
      method = {"singleTexture", "singleTextureWithLightmap", "doubleTexture"},
      at = @At(value = "NEW", target = "net/minecraft/client/gui/render/TextureSetup")
   )
   private static TextureSetup templar$reuseBindings(
      GpuTextureView t0, GpuTextureView t1, GpuTextureView t2, GpuSampler s0, GpuSampler s1, GpuSampler s2, Operation<TextureSetup> original
   ) {
      if (!FontGenerationUtil.ENABLED) {
         return (TextureSetup)original.call(new Object[]{t0, t1, t2, s0, s1, s2});
      }

      ThreadCaches cache = ThreadCaches.current();
      TextureSetup hit = cache.find(t0, t1, t2, s0, s1, s2);
      if (hit != null) {
         return hit;
      }

      TextureSetup setup = (TextureSetup)original.call(new Object[]{t0, t1, t2, s0, s1, s2});
      cache.remember(setup);
      return setup;
   }
}
