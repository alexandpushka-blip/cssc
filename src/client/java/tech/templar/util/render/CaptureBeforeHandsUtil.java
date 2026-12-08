package tech.templar.util.render;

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
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class CaptureBeforeHandsUtil {
   public static final int SETTINGS_SIZE = new Std140SizeCalculator().putVec4().putVec4().get();
   public static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/shader_hands_fire");
   public static final float DIFF_THRESHOLD = 0.01F;
   public static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/shader_hands_fire"))
         .withVertexShader(SHADER)
         .withFragmentShader(SHADER)
         .withBindGroupLayout(
            BindGroupLayout.builder().withSampler("BeforeSampler").withSampler("AfterSampler").withUniform("HandsSettings", UniformType.UNIFORM_BUFFER).build()
         )
         .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static GpuTexture beforeTexture;
   public static GpuTextureView beforeView;
   public static GpuTexture afterTexture;
   public static GpuTextureView afterView;
   public static GpuBuffer settingsBuffer;
   public static GpuBuffer dummyVertexBuffer;
   public static boolean beforeValid;

   public static void captureBeforeHands() {
      RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      if (main != null && main.width > 0 && main.height > 0) {
         ensureTextures(main.width, main.height);
         if (beforeTexture != null && !beforeTexture.isClosed()) {
            RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(main.getColorTexture(), beforeTexture, 0, 0, 0, 0, 0, main.width, main.height);
            beforeValid = true;
         }
      }
   }

   public static void render(float speed, float scale, float intensity, float alpha) {
      Minecraft mc = Minecraft.getInstance();
      RenderTarget main = mc.gameRenderer.mainRenderTarget();
      if (main != null && beforeValid && main.width > 0 && main.height > 0) {
         ensureTextures(main.width, main.height);
         if (beforeView != null && afterView != null && afterTexture != null && !afterTexture.isClosed()) {
            RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(main.getColorTexture(), afterTexture, 0, 0, 0, 0, 0, main.width, main.height);
            uploadSettings(main.width, main.height, speed, scale, intensity, alpha);
            GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);

            try {
               RenderPass renderPass = RenderSystem.getDevice()
                  .createCommandEncoder()
                  .createRenderPass(
                     () -> "templar/shader_hands_fire", main.getColorTextureView(), Optional.empty(), main.getDepthTextureView(), OptionalDouble.empty()
                  );

               try {
                  renderPass.setPipeline(PIPELINE);
                  renderPass.setUniform("HandsSettings", settingsBuffer);
                  renderPass.bindTexture("BeforeSampler", beforeView, sampler);
                  renderPass.bindTexture("AfterSampler", afterView, sampler);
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
            } finally {
               beforeValid = false;
            }
         }
      }
   }

   public static void destroy() {
      beforeValid = false;
      if (beforeView != null) {
         beforeView.close();
      }

      if (afterView != null) {
         afterView.close();
      }

      if (beforeTexture != null) {
         beforeTexture.close();
      }

      if (afterTexture != null) {
         afterTexture.close();
      }

      if (settingsBuffer != null) {
         settingsBuffer.close();
      }

      if (dummyVertexBuffer != null) {
         dummyVertexBuffer.close();
      }

      beforeView = null;
      afterView = null;
      beforeTexture = null;
      afterTexture = null;
      settingsBuffer = null;
      dummyVertexBuffer = null;
   }

   public static void ensureTextures(int width, int height) {
      if (beforeTexture == null
         || beforeTexture.isClosed()
         || afterTexture == null
         || afterTexture.isClosed()
         || beforeTexture.getWidth(0) != width
         || beforeTexture.getHeight(0) != height
         || afterTexture.getWidth(0) != width
         || afterTexture.getHeight(0) != height) {
         closeTextures();
         beforeTexture = createTexture("Templar shader hands before", width, height);
         afterTexture = createTexture("Templar shader hands after", width, height);
         beforeView = RenderSystem.getDevice().createTextureView(beforeTexture);
         afterView = RenderSystem.getDevice().createTextureView(afterTexture);
         beforeValid = false;
      }
   }

   public static GpuTexture createTexture(String label, int width, int height) {
      return RenderSystem.getDevice().createTexture(() -> label, 5, GpuFormat.RGBA8_UNORM, width, height, 1, 1);
   }

   public static void closeTextures() {
      if (beforeView != null) {
         beforeView.close();
      }

      if (afterView != null) {
         afterView.close();
      }

      if (beforeTexture != null) {
         beforeTexture.close();
      }

      if (afterTexture != null) {
         afterTexture.close();
      }

      beforeView = null;
      afterView = null;
      beforeTexture = null;
      afterTexture = null;
   }

   public static void uploadSettings(int width, int height, float speed, float scale, float intensity, float alpha) {
      if (settingsBuffer == null || settingsBuffer.isClosed()) {
         settingsBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar shader hands settings", 136, SETTINGS_SIZE);
      }

      float time = (float)(System.currentTimeMillis() % 100000L) / 1000.0F;
      MemoryStack memoryStack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(memoryStack, SETTINGS_SIZE)
            .putVec4(1.0F / width, 1.0F / height, time, Math.clamp(alpha, 0.0F, 1.0F))
            .putVec4(Math.max(0.001F, speed), Math.max(0.1F, scale), Math.max(0.0F, intensity), 0.01F)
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
         dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar shader hands dummy vertex", 32, dummyData);
      } finally {
         MemoryUtil.memFree(dummyData);
      }

      return dummyVertexBuffer;
   }
}
