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
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class ShaderEspRenderer {
   public static final int ESP_SETTINGS_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().get();
   public static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/shader_esp");
   public static final RenderPipeline ESP_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/shader_esp"))
         .withVertexShader(SHADER)
         .withFragmentShader(SHADER)
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler0").withUniform("EspSettings", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static GpuBuffer dummyVertexBuffer;
   public static GpuBuffer settingsBuffer;
   public static GpuTexture maskTexture;
   public static GpuTextureView maskView;
   public static boolean maskValid;
   public static GpuTexture transparentTexture;
   public static GpuTextureView transparentView;

   public static boolean captureMask() {
      RenderTarget outline = Minecraft.getInstance().levelRenderer.entityOutlineTarget();
      if (outline == null || outline.width == 0 || outline.height == 0) {
         maskValid = false;
         return false;
      }

      if (outline.getColorTexture() == null) {
         maskValid = false;
         return false;
      }

      try {
         ensureMaskTexture(outline.width, outline.height);
         RenderSystem.getDevice()
            .createCommandEncoder()
            .copyTextureToTexture(outline.getColorTexture(), maskTexture, 0, 0, 0, 0, 0, outline.width, outline.height);
         maskValid = true;
         return true;
      } catch (Throwable t) {
         maskValid = false;
         t.printStackTrace();
         return false;
      }
   }

   public static boolean hasMask() {
      return maskValid && maskTexture != null && !maskTexture.isClosed();
   }

   public static void runInvisibleOutlineBlit() {
      RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      if (main != null && main.getColorTextureView() != null) {
         ensureTransparentTexture();
         if (transparentView != null) {
            RenderPass renderPass = RenderSystem.getDevice()
               .createCommandEncoder()
               .createRenderPass(() -> "templar/invisible_entity_outline_blit", main.getColorTextureView(), Optional.empty());

            try {
               renderPass.setPipeline(RenderPipelines.ENTITY_OUTLINE_BLIT);
               RenderSystem.bindDefaultUniforms(renderPass);
               renderPass.bindTexture("InSampler", transparentView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
               renderPass.draw(3, 1, 0, 0);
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
      }
   }

   public static void ensureTransparentTexture() {
      if (transparentTexture == null || transparentTexture.isClosed() || transparentView == null) {
         if (transparentView != null) {
            transparentView.close();
         }

         if (transparentTexture != null) {
            transparentTexture.close();
         }

         transparentTexture = RenderSystem.getDevice().createTexture(() -> "Templar transparent outline source", 13, GpuFormat.RGBA8_UNORM, 1, 1, 1, 1);
         transparentView = RenderSystem.getDevice().createTextureView(transparentTexture);
         RenderSystem.getDevice().createCommandEncoder().clearColorTexture(transparentTexture, new Vector4f(0.0F));
      }
   }

   public static void ensureMaskTexture(int width, int height) {
      if (maskTexture == null || maskTexture.isClosed() || maskTexture.getWidth(0) != width || maskTexture.getHeight(0) != height) {
         if (maskView != null) {
            maskView.close();
         }

         if (maskTexture != null) {
            maskTexture.close();
         }

         maskTexture = RenderSystem.getDevice().createTexture(() -> "Templar shader esp mask", 5, GpuFormat.RGBA8_UNORM, width, height, 1, 1);
         maskView = RenderSystem.getDevice().createTextureView(maskTexture);
         maskValid = false;
      }
   }

   public static void render(int mode, int color, int gradientColor, float glowWidthPx, float fillOpacity) {
      Minecraft mc = Minecraft.getInstance();
      RenderTarget main = mc.gameRenderer.mainRenderTarget();
      if (main != null && main.getColorTextureView() != null) {
         if (maskValid && maskTexture != null && !maskTexture.isClosed() && maskView != null) {
            int width = maskTexture.getWidth(0);
            int height = maskTexture.getHeight(0);
            if (width > 0 && height > 0) {
               try {
                  uploadSettings(mode, color, gradientColor, glowWidthPx, fillOpacity, width, height);
                  GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                  RenderPass renderPass = RenderSystem.getDevice()
                     .createCommandEncoder()
                     .createRenderPass(() -> "templar/shader_esp", main.getColorTextureView(), Optional.empty());

                  try {
                     renderPass.setPipeline(ESP_PIPELINE);
                     renderPass.setUniform("EspSettings", settingsBuffer);
                     renderPass.bindTexture("Sampler0", maskView, sampler);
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
                  t.printStackTrace();
               }
            }
         }
      }
   }

   public static void uploadSettings(int mode, int color, int gradientColor, float glowWidthPx, float fillOpacity, int width, int height) {
      if (settingsBuffer == null || settingsBuffer.isClosed()) {
         settingsBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar shader esp settings", 136, ESP_SETTINGS_SIZE);
      }

      float r = (color >> 16 & 0xFF) / 255.0F;
      float g = (color >> 8 & 0xFF) / 255.0F;
      float b = (color & 0xFF) / 255.0F;
      float a = (color >>> 24 & 0xFF) / 255.0F;
      float r2 = (gradientColor >> 16 & 0xFF) / 255.0F;
      float g2 = (gradientColor >> 8 & 0xFF) / 255.0F;
      float b2 = (gradientColor & 0xFF) / 255.0F;
      float time = (float)(System.currentTimeMillis() % 100000L) / 1000.0F;
      MemoryStack memoryStack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(memoryStack, ESP_SETTINGS_SIZE)
            .putVec4(r, g, b, a)
            .putVec4(r2, g2, b2, 1.0F)
            .putVec4(1.0F / width, 1.0F / height, glowWidthPx, mode)
            .putVec4(fillOpacity, time, 0.0F, 0.0F)
            .get();
         RenderSystem.getDevice().createCommandEncoder().writeToBuffer(settingsBuffer.slice(), data);
      } catch (Throwable throwable) {
         if (memoryStack != null) {
            try {
               memoryStack.close();
            } catch (Throwable localThrowable) {
               throwable.addSuppressed(localThrowable);
            }
         }

         throw throwable;
      }

      if (memoryStack != null) {
         memoryStack.close();
      }
   }

   public static GpuBuffer getDummyVertexBuffer() {
      if (dummyVertexBuffer != null && !dummyVertexBuffer.isClosed()) {
         return dummyVertexBuffer;
      }

      ByteBuffer dummyData = MemoryUtil.memAlloc(4);
      dummyData.putInt(0).flip();

      try {
         dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar shader esp dummy vertex", 32, dummyData);
      } finally {
         MemoryUtil.memFree(dummyData);
      }

      return dummyVertexBuffer;
   }
}
