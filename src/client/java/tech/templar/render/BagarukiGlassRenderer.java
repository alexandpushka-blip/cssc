package tech.templar.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryStack;

public final class BagarukiGlassRenderer {
   public static final Identifier VSH = Identifier.fromNamespaceAndPath("templar", "core/bagaruki");
   public static final int GLASS_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().putVec4().get();
   public static final RenderPipeline PIPE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/bagaruki_glass_composite"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/bagaruki_glass_composite"))
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withSampler("SceneSampler")
               .withSampler("BlurSampler")
               .withSampler("MaskSampler")
               .withUniform("GlassData", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public GpuBuffer ubo;

   public void render(
      CommandEncoder enc,
      GpuBuffer dummy,
      GpuTextureView target,
      GpuTextureView scene,
      GpuTextureView blur,
      GpuTextureView mask,
      int width,
      int height,
      float saturation,
      float reflect,
      int tintArgb,
      float tintIntensity,
      float edgeGlowIntensity,
      float edgeSoftness,
      float time,
      float iceIntensity,
      float frostScale,
      float crackIntensity,
      float smokeAmount,
      float smokeScale,
      float smokeSpeed,
      float smokeReach
   ) {
      this.ensureUbo();
      float tr = (tintArgb >> 16 & 0xFF) / 255.0F;
      float tg = (tintArgb >> 8 & 0xFF) / 255.0F;
      float tb = (tintArgb & 0xFF) / 255.0F;
      float ta = (tintArgb >>> 24 & 0xFF) / 255.0F;
      if (ta <= 0.0F) {
         ta = 1.0F;
      }

      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, GLASS_SIZE)
            .putVec4(width, height, saturation, reflect)
            .putVec4(tr, tg, tb, ta)
            .putVec4(tintIntensity, edgeGlowIntensity, edgeSoftness, 0.0F)
            .putVec4(time, iceIntensity, frostScale, crackIntensity)
            .putVec4(smokeAmount, smokeScale, smokeSpeed, smokeReach)
            .get();
         enc.writeToBuffer(this.ubo.slice(), data);
      } catch (Throwable throwable) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable localThrowable) {
               throwable.addSuppressed(localThrowable);
            }
         }

         throw throwable;
      }

      if (stack != null) {
         stack.close();
      }

      GpuSampler nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
      GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      RenderPass rp = enc.createRenderPass(() -> "templar/bagaruki_glass", target, Optional.empty());

      try {
         rp.setPipeline(PIPE);
         rp.bindTexture("SceneSampler", scene, nearest);
         rp.bindTexture("BlurSampler", blur, linear);
         rp.bindTexture("MaskSampler", mask, linear);
         rp.setUniform("GlassData", this.ubo);
         rp.draw(6, 1, 0, 0);
      } catch (Throwable throwable2) {
         if (rp != null) {
            try {
               rp.close();
            } catch (Throwable throwable3) {
               throwable2.addSuppressed(throwable3);
            }
         }

         throw throwable2;
      }

      if (rp != null) {
         rp.close();
      }
   }

   public void ensureUbo() {
      if (this.ubo == null || this.ubo.isClosed()) {
         this.ubo = RenderSystem.getDevice().createBuffer(() -> "Templar bagaruki glass", 136, GLASS_SIZE);
      }
   }

   public void close() {
      if (this.ubo != null) {
         this.ubo.close();
         this.ubo = null;
      }
   }
}
