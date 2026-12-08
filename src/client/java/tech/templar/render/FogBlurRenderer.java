package tech.templar.render;
import tech.templar.util.render.UiFramebuffer;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class FogBlurRenderer {
   public static final Identifier BLUR_SHADER = Identifier.fromNamespaceAndPath("templar", "core/fogblur_blur");
   public static final Identifier MASK_SHADER = Identifier.fromNamespaceAndPath("templar", "core/fogblur_mask");
   public static final Identifier COMPOSITE_SHADER = Identifier.fromNamespaceAndPath("templar", "core/fogblur_composite");
   public static final int BLUR_SIZE = new Std140SizeCalculator().putVec4().get();
   public static final int FOG_SIZE = new Std140SizeCalculator().putMat4f().putVec4().putVec4().putVec4().get();
   public static final RenderPipeline BLUR_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/fogblur_blur"))
         .withVertexShader(BLUR_SHADER)
         .withFragmentShader(BLUR_SHADER)
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler0").withUniform("BlurParams", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline MASK_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/fogblur_mask"))
         .withVertexShader(MASK_SHADER)
         .withFragmentShader(MASK_SHADER)
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withSampler("Sampler0")
               .withSampler("DepthSampler")
               .withUniform("BlurParams", UniformType.UNIFORM_BUFFER)
               .withUniform("FogParams", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline COMPOSITE_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/fogblur_composite"))
         .withVertexShader(COMPOSITE_SHADER)
         .withFragmentShader(COMPOSITE_SHADER)
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withSampler("LightSampler")
               .withSampler("HeavySampler")
               .withSampler("DepthSampler")
               .withUniform("FogParams", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static GpuBuffer dummyVertexBuffer;
   public static GpuBuffer blurBuffer;
   public static GpuBuffer fogBuffer;
   public static GpuTexture halfA;
   public static GpuTexture halfB;
   public static GpuTexture quartA;
   public static GpuTexture quartB;
   public static GpuTextureView halfAView;
   public static GpuTextureView halfBView;
   public static GpuTextureView quartAView;
   public static GpuTextureView quartBView;
   public static int texW = -1;
   public static int texH = -1;
   public static int halfW;
   public static int halfH;
   public static int quartW;
   public static int quartH;
   public static boolean disabled;

   public static void clear() {
      closeTextures();
      disabled = false;
   }

   public static void apply(float strength, float distanceBlocks, float opacity, Matrix4fc invViewProj, float camY, int tintRgb, float tintStrength) {
      if (!disabled) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget main = mc.gameRenderer.mainRenderTarget();
         if (main != null && main.getColorTextureView() != null && main.getDepthTextureView() != null) {
            int w = main.width;
            int h = main.height;
            if (w > 0 && h > 0 && !(opacity <= 0.001F)) {
               try {
                  ensureTextures(w, h);
                  GpuTextureView depthView = UiFramebuffer.view();
                  if (depthView == null) {
                     return;
                  }

                  float spread = Mth.clamp(strength * 0.4F, 0.6F, 6.0F);
                  uploadFogParams(opacity, distanceBlocks, invViewProj, camY, tintRgb, tintStrength);
                  maskBlurPass(main.getColorTextureView(), depthView, halfAView, spread / halfW, 0.0F);
                  blurPass(halfAView, halfBView, 0.0F, spread / halfH);
                  blurPass(halfBView, quartAView, spread / quartW, 0.0F);
                  blurPass(quartAView, quartBView, 0.0F, spread / quartH);
                  int extra = strength >= 12.0F ? 2 : (strength >= 7.0F ? 1 : 0);

                  for (int i = 0; i < extra; i++) {
                     blurPass(quartBView, quartAView, spread / quartW, 0.0F);
                     blurPass(quartAView, quartBView, 0.0F, spread / quartH);
                  }

                  composite(main, depthView);
               } catch (Throwable t) {
                  disabled = true;
                  t.printStackTrace();
                  closeTextures();
               }
            }
         }
      }
   }

   public static void blurPass(GpuTextureView source, GpuTextureView target, float stepX, float stepY) {
      uploadBlur(stepX, stepY);
      GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "templar/fogblur_blur", target, Optional.empty());

      try {
         renderPass.setPipeline(BLUR_PIPELINE);
         renderPass.setUniform("BlurParams", blurBuffer);
         renderPass.bindTexture("Sampler0", source, sampler);
         renderPass.draw(6, 1, 0, 0);
      } catch (Throwable throwable) {
         if (renderPass != null) {
            try {
               renderPass.close();
            } catch (Throwable localThrowable) {
               throwable.addSuppressed(localThrowable);
            }
         }

         throw throwable;
      }

      if (renderPass != null) {
         renderPass.close();
      }
   }

   public static void maskBlurPass(GpuTextureView scene, GpuTextureView depth, GpuTextureView target, float stepX, float stepY) {
      uploadBlur(stepX, stepY);
      GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      GpuSampler nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
      RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "templar/fogblur_mask", target, Optional.empty());

      try {
         renderPass.setPipeline(MASK_PIPELINE);
         renderPass.setUniform("BlurParams", blurBuffer);
         renderPass.setUniform("FogParams", fogBuffer);
         renderPass.bindTexture("Sampler0", scene, linear);
         renderPass.bindTexture("DepthSampler", depth, nearest);
         renderPass.draw(6, 1, 0, 0);
      } catch (Throwable throwable) {
         if (renderPass != null) {
            try {
               renderPass.close();
            } catch (Throwable localThrowable) {
               throwable.addSuppressed(localThrowable);
            }
         }

         throw throwable;
      }

      if (renderPass != null) {
         renderPass.close();
      }
   }

   public static void uploadFogParams(float opacity, float distanceBlocks, Matrix4fc invViewProj, float camY, int tintRgb, float tintStrength) {
      float renderBlocks = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0F;
      float viewFar = Math.max(64.0F, renderBlocks * 0.85F);
      float minRatio = Mth.clamp(distanceBlocks / viewFar, 0.0F, 0.9F);
      float maxRatio = 0.999F;
      float midRatio = Mth.clamp(minRatio + (maxRatio - minRatio) * 0.5F, minRatio + 0.01F, maxRatio - 0.01F);
      uploadFog(invViewProj, opacity, camY, viewFar, minRatio, midRatio, maxRatio, tintRgb, tintStrength);
   }

   public static void composite(RenderTarget main, GpuTextureView depthView) {
      GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      GpuSampler nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
      RenderPass renderPass = RenderSystem.getDevice()
         .createCommandEncoder()
         .createRenderPass(() -> "templar/fogblur_composite", main.getColorTextureView(), Optional.empty());

      try {
         renderPass.setPipeline(COMPOSITE_PIPELINE);
         renderPass.setUniform("FogParams", fogBuffer);
         renderPass.bindTexture("LightSampler", halfBView, linear);
         renderPass.bindTexture("HeavySampler", quartBView, linear);
         renderPass.bindTexture("DepthSampler", depthView, nearest);
         renderPass.draw(6, 1, 0, 0);
      } catch (Throwable throwable) {
         if (renderPass != null) {
            try {
               renderPass.close();
            } catch (Throwable localThrowable) {
               throwable.addSuppressed(localThrowable);
            }
         }

         throw throwable;
      }

      if (renderPass != null) {
         renderPass.close();
      }
   }

   public static void uploadBlur(float stepX, float stepY) {
      if (blurBuffer == null || blurBuffer.isClosed()) {
         blurBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar fogblur blur params", 136, BLUR_SIZE);
      }

      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, BLUR_SIZE).putVec4(stepX, stepY, 0.0F, 0.0F).get();
         RenderSystem.getDevice().createCommandEncoder().writeToBuffer(blurBuffer.slice(), data);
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

   public static void uploadFog(
      Matrix4fc invViewProj, float opacity, float camY, float viewFar, float minRatio, float midRatio, float maxRatio, int tintRgb, float tintStrength
   ) {
      if (fogBuffer == null || fogBuffer.isClosed()) {
         fogBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar fogblur fog params", 136, FOG_SIZE);
      }

      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, FOG_SIZE)
            .putMat4f(invViewProj)
            .putVec4(opacity, camY, viewFar, 0.0F)
            .putVec4(minRatio, midRatio, maxRatio, 0.0F)
            .putVec4((tintRgb >> 16 & 0xFF) / 255.0F, (tintRgb >> 8 & 0xFF) / 255.0F, (tintRgb & 0xFF) / 255.0F, tintStrength)
            .get();
         RenderSystem.getDevice().createCommandEncoder().writeToBuffer(fogBuffer.slice(), data);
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

   public static void ensureTextures(int w, int h) {
      if (halfA == null || halfA.isClosed() || texW != w || texH != h) {
         closeTextures();
         halfW = Math.max(1, w / 2);
         halfH = Math.max(1, h / 2);
         quartW = Math.max(1, w / 4);
         quartH = Math.max(1, h / 4);
         GpuDevice device = RenderSystem.getDevice();
         halfA = device.createTexture(() -> "Templar fogblur half A", 12, GpuFormat.RGBA8_UNORM, halfW, halfH, 1, 1);
         halfAView = device.createTextureView(halfA);
         halfB = device.createTexture(() -> "Templar fogblur half B", 12, GpuFormat.RGBA8_UNORM, halfW, halfH, 1, 1);
         halfBView = device.createTextureView(halfB);
         quartA = device.createTexture(() -> "Templar fogblur quart A", 12, GpuFormat.RGBA8_UNORM, quartW, quartH, 1, 1);
         quartAView = device.createTextureView(quartA);
         quartB = device.createTexture(() -> "Templar fogblur quart B", 12, GpuFormat.RGBA8_UNORM, quartW, quartH, 1, 1);
         quartBView = device.createTextureView(quartB);
         texW = w;
         texH = h;
      }
   }

   public static void closeTextures() {
      if (halfAView != null) {
         halfAView.close();
         halfAView = null;
      }

      if (halfA != null) {
         halfA.close();
         halfA = null;
      }

      if (halfBView != null) {
         halfBView.close();
         halfBView = null;
      }

      if (halfB != null) {
         halfB.close();
         halfB = null;
      }

      if (quartAView != null) {
         quartAView.close();
         quartAView = null;
      }

      if (quartA != null) {
         quartA.close();
         quartA = null;
      }

      if (quartBView != null) {
         quartBView.close();
         quartBView = null;
      }

      if (quartB != null) {
         quartB.close();
         quartB = null;
      }

      texH = -1;
      texW = -1;
   }

   public static GpuBuffer dummyVertexBuffer() {
      if (dummyVertexBuffer != null && !dummyVertexBuffer.isClosed()) {
         return dummyVertexBuffer;
      }

      ByteBuffer data = MemoryUtil.memAlloc(4);
      data.putInt(0).flip();

      try {
         dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar fogblur dummy vertex", 32, data);
      } finally {
         MemoryUtil.memFree(data);
      }

      return dummyVertexBuffer;
   }
}
