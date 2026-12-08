package tech.templar.util.io;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class ShutdownUtil {
   public static final int MAX_VERTICES = 36;
   public static final int VERTEX_STRIDE = 16;
   public static final int BUFFER_SIZE = 576;
   public static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   public static final Vector3f MODEL_OFFSET = new Vector3f();
   public static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   public static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/blockoverlay_solar");
   public static final int PARAMS_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().get();
   public static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/blockoverlay_solar"))
         .withVertexShader(SHADER)
         .withFragmentShader(SHADER)
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
               .withUniform("Projection", UniformType.UNIFORM_BUFFER)
               .withUniform("SolarParams", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static GpuBuffer paramsBuffer;
   public static ByteBuffer staging;
   public static int vertexCount;

   public static void shutdown() {
      if (paramsBuffer != null) {
         paramsBuffer.close();
         paramsBuffer = null;
      }

      if (staging != null) {
         MemoryUtil.memFree(staging);
         staging = null;
      }

      vertexCount = 0;
   }

   public static void begin() {
      if (staging == null) {
         staging = MemoryUtil.memAlloc(576);
      }

      staging.clear();
      vertexCount = 0;
   }

   public static void tri(float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, int argb) {
      if (vertexCount + 3 <= 36) {
         putVertex(x1, y1, z1, argb);
         putVertex(x2, y2, z2, argb);
         putVertex(x3, y3, z3, argb);
         vertexCount += 3;
      }
   }

   public static void putVertex(float x, float y, float z, int argb) {
      staging.putFloat(x)
         .putFloat(y)
         .putFloat(z)
         .put((byte)(argb >> 16 & 0xFF))
         .put((byte)(argb >> 8 & 0xFF))
         .put((byte)(argb & 0xFF))
         .put((byte)(argb >> 24 & 0xFF));
   }

   public static void flush(Vec3 cam, float time, int primary, int secondary, int accent, float scale) {
      if (vertexCount != 0) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget target = mc.gameRenderer.mainRenderTarget();
         if (target == null) {
            staging.clear();
            vertexCount = 0;
         } else {
            staging.flip();
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            GpuBufferSlice vertexSlice = encoder.transientMemory().uploadGpu(staging, 4L, 32);
            if (paramsBuffer == null || paramsBuffer.isClosed()) {
               paramsBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar solar overlay params", 136, PARAMS_SIZE);
            }

            MemoryStack stack = MemoryStack.stackPush();

            try {
               ByteBuffer data = Std140Builder.onStack(stack, PARAMS_SIZE)
                  .putVec4((float)(cam.x % 1024.0), (float)(cam.y % 1024.0), (float)(cam.z % 1024.0), time)
                  .putVec4((primary >> 16 & 0xFF) / 255.0F, (primary >> 8 & 0xFF) / 255.0F, (primary & 0xFF) / 255.0F, 1.0F)
                  .putVec4((secondary >> 16 & 0xFF) / 255.0F, (secondary >> 8 & 0xFF) / 255.0F, (secondary & 0xFF) / 255.0F, 1.0F)
                  .putVec4((accent >> 16 & 0xFF) / 255.0F, (accent >> 8 & 0xFF) / 255.0F, (accent & 0xFF) / 255.0F, scale)
                  .get();
               encoder.writeToBuffer(paramsBuffer.slice(), data);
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

            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
               .writeTransform(new Matrix4f(RenderSystem.getModelViewStack()), new Vector4f(COLOR_MODULATOR), MODEL_OFFSET, TEXTURE_MATRIX);
            RenderPass renderPass = encoder.createRenderPass(
               () -> "templar/blockoverlay_solar", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty()
            );

            try {
               renderPass.setPipeline(PIPELINE);
               RenderSystem.bindDefaultUniforms(renderPass);
               renderPass.setUniform("DynamicTransforms", transforms);
               renderPass.setUniform("SolarParams", paramsBuffer);
               renderPass.setVertexBuffer(0, vertexSlice);
               renderPass.draw(vertexCount, 1, 0, 0);
            } catch (Throwable throwable2) {
               if (renderPass != null) {
                  try {
                     renderPass.close();
                  } catch (Throwable throwable3) {
                     throwable2.addSuppressed(throwable3);
                  }
               }

               throw throwable2;
            }

            if (renderPass != null) {
               renderPass.close();
            }

            staging.clear();
            vertexCount = 0;
         }
      }
   }
}
