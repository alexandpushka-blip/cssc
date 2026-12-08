package tech.templar.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

public final class LineBatch {
   public static final int MAX_LINES = 2048;
   public static final int VERTEX_STRIDE = 16;
   public static final int BUFFER_SIZE = 65536;
   public static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   public static final Vector3f MODEL_OFFSET = new Vector3f();
   public static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   public static final RenderPipeline PIPELINE = RenderPipeline.builder(new Snippet[0])
      .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/tracers"))
      .withVertexShader("core/position_color")
      .withFragmentShader("core/position_color")
      .withBindGroupLayout(
         BindGroupLayout.builder().withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER).withUniform("Projection", UniformType.UNIFORM_BUFFER).build()
      )
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withDepthStencilState(Optional.empty())
      .withCull(false)
      .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
      .withPrimitiveTopology(PrimitiveTopology.DEBUG_LINES)
      .build();
   public static GpuBuffer vertexBuffer;
   public static ByteBuffer staging;
   public static int lineCount;
   public static double cameraX;
   public static double cameraY;
   public static double cameraZ;

   public static void begin() {
      if (staging == null) {
         staging = MemoryUtil.memAlloc(65536);
      }

      staging.clear();
      lineCount = 0;
      Vec3 cameraPosition = Minecraft.getInstance().gameRenderer.mainCamera().position();
      cameraX = cameraPosition.x;
      cameraY = cameraPosition.y;
      cameraZ = cameraPosition.z;
   }

   public static void line(double startX, double startY, double startZ, double endX, double endY, double endZ, int argb) {
      if (lineCount < 2048) {
         float x1 = (float)(startX - cameraX);
         float y1 = (float)(startY - cameraY);
         float z1 = (float)(startZ - cameraZ);
         float x2 = (float)(endX - cameraX);
         float y2 = (float)(endY - cameraY);
         float z2 = (float)(endZ - cameraZ);
         float deltaX = x2 - x1;
         float deltaY = y2 - y1;
         float deltaZ = z2 - z1;
         if (!(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ < 1.0E-10F)) {
            byte red = (byte)(argb >> 16 & 0xFF);
            byte green = (byte)(argb >> 8 & 0xFF);
            byte blue = (byte)(argb & 0xFF);
            byte alpha = (byte)(argb >>> 24 & 0xFF);
            putVertex(x1, y1, z1, red, green, blue, alpha);
            putVertex(x2, y2, z2, red, green, blue, alpha);
            lineCount++;
         }
      }
   }

   public static void flush() {
      if (lineCount != 0) {
         RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
         if (target == null) {
            reset();
         } else {
            staging.flip();
            if (vertexBuffer == null || vertexBuffer.isClosed()) {
               vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar tracer vertices", 40, 65536L);
            }

            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(vertexBuffer.slice(0L, staging.remaining()), staging);
            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
               .writeTransform(new Matrix4f(RenderSystem.getModelViewStack()), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
            int indexCount = lineCount * 2;
            AutoStorageIndexBuffer sequentialIndices = RenderSystem.getSequentialBuffer(PrimitiveTopology.DEBUG_LINES);
            GpuBuffer indexBuffer = sequentialIndices.getBuffer(indexCount);
            RenderPass renderPass = RenderSystem.getDevice()
               .createCommandEncoder()
               .createRenderPass(() -> "templar/tracers", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty());

            try {
               renderPass.setPipeline(PIPELINE);
               RenderSystem.bindDefaultUniforms(renderPass);
               renderPass.setUniform("DynamicTransforms", transforms);
               renderPass.setVertexBuffer(0, vertexBuffer.slice());
               renderPass.setIndexBuffer(indexBuffer, sequentialIndices.type());
               renderPass.drawIndexed(indexCount, 1, 0, 0, 0);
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

            reset();
         }
      }
   }

   public static void putVertex(float x, float y, float z, byte red, byte green, byte blue, byte alpha) {
      staging.putFloat(x).putFloat(y).putFloat(z);
      staging.put(red).put(green).put(blue).put(alpha);
   }

   public static void reset() {
      staging.clear();
      lineCount = 0;
   }
}
