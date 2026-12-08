package tech.templar.render;

import com.mojang.blaze3d.GpuFormat;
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
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class Outline {
   public static final int LEVELS = 3;
   public static final Identifier VSH = Identifier.fromNamespaceAndPath("templar", "core/bagaruki");
   public static final int KAWASE_SIZE = new Std140SizeCalculator().putVec4().get();
   public static final int OUTLINE_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().get();
   public static final RenderPipeline DOWN = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/bagaruki_outline_down"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/bagaruki_outline_down"))
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler0").withUniform("KawaseData", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline UP = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/bagaruki_outline_up"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/bagaruki_outline_up"))
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler0").withUniform("KawaseData", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline COMBINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/bagaruki_outline_combine"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/bagaruki_outline_combine"))
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withSampler("MaskSampler")
               .withSampler("GlowSampler")
               .withSampler("SceneSampler")
               .withUniform("OutlineData", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public final GpuTexture[] mips = new GpuTexture[3];
   public final GpuTextureView[] mipViews = new GpuTextureView[3];
   public final int[] mipW = new int[3];
   public final int[] mipH = new int[3];
   public GpuBuffer kawaseUbo;
   public GpuBuffer outlineUbo;
   public int lastW;
   public int lastH;

   public void render(
      CommandEncoder enc,
      GpuBuffer dummy,
      GpuTextureView target,
      GpuTextureView mask,
      GpuTextureView scene,
      int width,
      int height,
      int colorArgb,
      float intensity,
      float widthPx,
      boolean shimmer,
      float shimmerWidth,
      float shimmerT,
      float rimStrength,
      float outerBoost
   ) {
      this.ensure(width, height);
      this.ensureUbos();
      GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      float offset = 1.0F;
      GpuTextureView cur = mask;
      int cw = width;
      int ch = height;

      for (int i = 0; i < 3; i++) {
         this.writeKawase(enc, cw, ch, offset);
         int fi = i;
         GpuTextureView src = cur;
         RenderPass rp = enc.createRenderPass(() -> "templar/bagaruki_outline_down_" + fi, this.mipViews[fi], Optional.of(new Vector4f(0.0F)));

         try {
            rp.setPipeline(DOWN);
            rp.bindTexture("Sampler0", src, linear);
            rp.setUniform("KawaseData", this.kawaseUbo);
            rp.draw(6, 1, 0, 0);
         } catch (Throwable throwable) {
            if (rp != null) {
               try {
                  rp.close();
               } catch (Throwable localThrowable) {
                  throwable.addSuppressed(localThrowable);
               }
            }

            throw throwable;
         }

         if (rp != null) {
            rp.close();
         }

         cur = this.mipViews[i];
         cw = this.mipW[i];
         ch = this.mipH[i];
      }

      for (int i = 2; i > 0; i--) {
         this.writeKawase(enc, this.mipW[i], this.mipH[i], offset + 0.5F);
         int fi = i;
         RenderPass rp = enc.createRenderPass(() -> "templar/bagaruki_outline_up_" + (fi - 1), this.mipViews[fi - 1], Optional.of(new Vector4f(0.0F)));

         try {
            rp.setPipeline(UP);
            rp.bindTexture("Sampler0", this.mipViews[fi], linear);
            rp.setUniform("KawaseData", this.kawaseUbo);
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

      float r = (colorArgb >> 16 & 0xFF) / 255.0F;
      float g = (colorArgb >> 8 & 0xFF) / 255.0F;
      float b = (colorArgb & 0xFF) / 255.0F;
      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, OUTLINE_SIZE)
            .putVec4(r, g, b, intensity)
            .putVec4(1.0F / width, 1.0F / height, Math.max(1.0F, widthPx), shimmerT)
            .putVec4(shimmer ? 1.0F : 0.0F, shimmerWidth, 0.85F, 0.0F)
            .putVec4(rimStrength, outerBoost, 0.0F, 0.0F)
            .get();
         enc.writeToBuffer(this.outlineUbo.slice(), data);
      } catch (Throwable throwable4) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable throwable5) {
               throwable4.addSuppressed(throwable5);
            }
         }

         throw throwable4;
      }

      if (stack != null) {
         stack.close();
      }

      RenderPass rp = enc.createRenderPass(() -> "templar/bagaruki_outline_combine", target, Optional.empty());

      try {
         rp.setPipeline(COMBINE);
         rp.bindTexture("MaskSampler", mask, linear);
         rp.bindTexture("GlowSampler", this.mipViews[0], linear);
         rp.bindTexture("SceneSampler", scene, linear);
         rp.setUniform("OutlineData", this.outlineUbo);
         rp.draw(6, 1, 0, 0);
      } catch (Throwable throwable6) {
         if (rp != null) {
            try {
               rp.close();
            } catch (Throwable throwable7) {
               throwable6.addSuppressed(throwable7);
            }
         }

         throw throwable6;
      }

      if (rp != null) {
         rp.close();
      }
   }

   public void writeKawase(CommandEncoder enc, int w, int h, float offset) {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, KAWASE_SIZE).putVec4(w, h, offset, 0.0F).get();
         enc.writeToBuffer(this.kawaseUbo.slice(), data);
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
   }

   public void ensureUbos() {
      if (this.kawaseUbo == null || this.kawaseUbo.isClosed()) {
         this.kawaseUbo = RenderSystem.getDevice().createBuffer(() -> "Templar bagaruki outline kawase", 136, KAWASE_SIZE);
      }

      if (this.outlineUbo == null || this.outlineUbo.isClosed()) {
         this.outlineUbo = RenderSystem.getDevice().createBuffer(() -> "Templar bagaruki outline", 136, OUTLINE_SIZE);
      }
   }

   public void ensure(int width, int height) {
      if (width != this.lastW || height != this.lastH || this.mips[0] == null || this.mips[0].isClosed()) {
         this.closeTextures();
         GpuDevice dev = RenderSystem.getDevice();
         int w = width;
         int h = height;

         for (int i = 0; i < 3; i++) {
            w = Math.max(1, w / 2);
            h = Math.max(1, h / 2);
            this.mipW[i] = w;
            this.mipH[i] = h;
            int idx = i;
            int fw = w;
            int fh = h;
            this.mips[i] = dev.createTexture(() -> "Templar bagaruki outline mip " + idx, 12, GpuFormat.RGBA8_UNORM, fw, fh, 1, 1);
            this.mipViews[i] = dev.createTextureView(this.mips[i]);
         }

         this.lastW = width;
         this.lastH = height;
      }
   }

   public void closeTextures() {
      for (int i = 0; i < 3; i++) {
         if (this.mipViews[i] != null) {
            this.mipViews[i].close();
            this.mipViews[i] = null;
         }

         if (this.mips[i] != null) {
            this.mips[i].close();
            this.mips[i] = null;
         }
      }

      this.lastW = this.lastH = 0;
   }

   public void close() {
      this.closeTextures();
      if (this.kawaseUbo != null) {
         this.kawaseUbo.close();
         this.kawaseUbo = null;
      }

      if (this.outlineUbo != null) {
         this.outlineUbo.close();
         this.outlineUbo = null;
      }
   }
}
