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
import com.mojang.blaze3d.systems.CommandEncoder;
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

public final class NightModeRenderer {
   public static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/night_mode");
   public static final int INFO_SIZE = new Std140SizeCalculator().putVec4().get();
   public static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/night_mode"))
         .withVertexShader(SHADER)
         .withFragmentShader(SHADER)
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler0").withUniform("NightModeInfo", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static GpuBuffer vertexBuffer;
   public static GpuBuffer infoBuffer;
   public static GpuTexture scene;
   public static GpuTextureView sceneView;
   public static int width = -1;
   public static int height = -1;
   public static boolean disabled;

   public static void apply(float darkness, float saturation) {
      if (!disabled && (!(darkness <= 0.001F) || !(Math.abs(saturation - 1.0F) <= 0.001F))) {
         RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
         if (main != null && main.getColorTextureView() != null && main.width > 0 && main.height > 0) {
            try {
               ensure(main.width, main.height);
               CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
               encoder.copyTextureToTexture(main.getColorTexture(), scene, 0, 0, 0, 0, 0, main.width, main.height);
               if (infoBuffer == null || infoBuffer.isClosed()) {
                  infoBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar NightMode settings", 136, INFO_SIZE);
               }

               MemoryStack stack = MemoryStack.stackPush();

               try {
                  encoder.writeToBuffer(infoBuffer.slice(), Std140Builder.onStack(stack, INFO_SIZE).putVec4(darkness, saturation, 0.0F, 0.0F).get());
               } catch (Throwable localThrowable) {
                  if (stack != null) {
                     try {
                        stack.close();
                     } catch (Throwable throwable2) {
                        localThrowable.addSuppressed(throwable2);
                     }
                  }

                  throw localThrowable;
               }

               if (stack != null) {
                  stack.close();
               }

               GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
               RenderPass pass = encoder.createRenderPass(() -> "templar/night_mode", main.getColorTextureView(), Optional.empty());

               try {
                  pass.setPipeline(PIPELINE);
                  pass.setUniform("NightModeInfo", infoBuffer);
                  pass.bindTexture("Sampler0", sceneView, sampler);
                  pass.draw(6, 1, 0, 0);
               } catch (Throwable throwable3) {
                  if (pass != null) {
                     try {
                        pass.close();
                     } catch (Throwable throwable4) {
                        throwable3.addSuppressed(throwable4);
                     }
                  }

                  throw throwable3;
               }

               if (pass != null) {
                  pass.close();
               }
            } catch (Throwable throwable) {
               disabled = true;
               throwable.printStackTrace();
               clear();
            }
         }
      }
   }

   public static void clear() {
      if (sceneView != null) {
         sceneView.close();
         sceneView = null;
      }

      if (scene != null) {
         scene.close();
         scene = null;
      }

      height = -1;
      width = -1;
   }

   public static void ensure(int w, int h) {
      if (scene == null || scene.isClosed() || width != w || height != h) {
         clear();
         scene = RenderSystem.getDevice().createTexture(() -> "Templar NightMode scene", 5, GpuFormat.RGBA8_UNORM, w, h, 1, 1);
         sceneView = RenderSystem.getDevice().createTextureView(scene);
         width = w;
         height = h;
      }
   }

   public static GpuBuffer vertexBuffer() {
      if (vertexBuffer != null && !vertexBuffer.isClosed()) {
         return vertexBuffer;
      }

      ByteBuffer bytes = MemoryUtil.memAlloc(4);
      bytes.putInt(0).flip();

      try {
         vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar NightMode vertex", 32, bytes);
      } finally {
         MemoryUtil.memFree(bytes);
      }

      return vertexBuffer;
   }
}
