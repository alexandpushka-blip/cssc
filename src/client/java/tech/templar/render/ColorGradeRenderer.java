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
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.shaders.UniformType;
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
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class ColorGradeRenderer {
   public static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/colorgrade");
   public static final int SETTINGS_SIZE = new Std140SizeCalculator().putVec4().putVec4().get();
   public static final RenderPipeline GRADE_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/colorgrade"))
         .withVertexShader(SHADER)
         .withFragmentShader(SHADER)
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler0").withUniform("GradeSettings", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static GpuBuffer dummyVertexBuffer;
   public static GpuBuffer settingsBuffer;
   public static GpuTexture sceneTexture;
   public static GpuTextureView sceneView;
   public static int texW = -1;
   public static int texH = -1;
   public static boolean disabled;

   public static void clear() {
      disabled = false;
      closeTextures();
   }

   public static void apply(float saturation, float gamma, float contrast, float strength) {
      apply(saturation, gamma, contrast, strength, 1.0F);
   }

   public static void apply(float saturation, float gamma, float contrast, float strength, float worldSaturation) {
      if (!disabled && (!(strength <= 0.001F) || !(Math.abs(worldSaturation - 1.0F) <= 0.001F))) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget main = mc.gameRenderer.mainRenderTarget();
         if (main != null && main.getColorTextureView() != null) {
            int w = main.width;
            int h = main.height;
            if (w > 0 && h > 0) {
               try {
                  ensureTexture(w, h);
                  RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(main.getColorTexture(), sceneTexture, 0, 0, 0, 0, 0, w, h);
                  uploadSettings(saturation, gamma, contrast, strength, worldSaturation);
                  GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
                  RenderPass renderPass = RenderSystem.getDevice()
                     .createCommandEncoder()
                     .createRenderPass(() -> "templar/colorgrade", main.getColorTextureView(), Optional.empty());

                  try {
                     renderPass.setPipeline(GRADE_PIPELINE);
                     renderPass.setUniform("GradeSettings", settingsBuffer);
                     renderPass.bindTexture("Sampler0", sceneView, sampler);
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
               } catch (Throwable t) {
                  disabled = true;
                  t.printStackTrace();
                  closeTextures();
               }
            }
         }
      }
   }

   public static void uploadSettings(float saturation, float gamma, float contrast, float strength, float worldSaturation) {
      if (settingsBuffer == null || settingsBuffer.isClosed()) {
         settingsBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar colorgrade settings", 136, SETTINGS_SIZE);
      }

      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, SETTINGS_SIZE)
            .putVec4(saturation, gamma, contrast, strength)
            .putVec4(worldSaturation, 0.0F, 0.0F, 0.0F)
            .get();
         RenderSystem.getDevice().createCommandEncoder().writeToBuffer(settingsBuffer.slice(), data);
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

   public static void ensureTexture(int w, int h) {
      if (sceneTexture == null || sceneTexture.isClosed() || texW != w || texH != h) {
         closeTextures();
         sceneTexture = RenderSystem.getDevice().createTexture(() -> "Templar colorgrade scene", 5, GpuFormat.RGBA8_UNORM, w, h, 1, 1);
         sceneView = RenderSystem.getDevice().createTextureView(sceneTexture);
         texW = w;
         texH = h;
      }
   }

   public static void closeTextures() {
      if (sceneView != null) {
         sceneView.close();
         sceneView = null;
      }

      if (sceneTexture != null) {
         sceneTexture.close();
         sceneTexture = null;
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
         dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar colorgrade dummy vertex", 32, data);
      } finally {
         MemoryUtil.memFree(data);
      }

      return dummyVertexBuffer;
   }
}
