package tech.templar.render;

import com.ferra13671.cometrenderer.glsl.uniform.uniforms.SamplerUniform;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.function.BiConsumer;

public class TextureUniformBinder {
   public static final BiConsumer<SamplerUniform, GpuTextureView> GL_TEXTURE_VIEW = (samplerUniform, textureView) -> {
   };
}
