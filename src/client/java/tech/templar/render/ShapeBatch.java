package tech.templar.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

public final class ShapeBatch {
   public static final int MAX_VERTICES = 8192;
   public static final int VERTEX_STRIDE = 16;
   public static final int BUFFER_SIZE = 131072;
   public static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   public static final Vector3f MODEL_OFFSET = new Vector3f();
   public static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   public static final RenderPipeline SHAPE_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/shapes"))
         .withVertexShader("core/position_color")
         .withFragmentShader("core/position_color")
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
               .withUniform("Projection", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
         .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
         .withCull(false)
         .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline SHAPE_PIPELINE_NO_DEPTH = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/shapes_xray"))
         .withVertexShader("core/position_color")
         .withFragmentShader("core/position_color")
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
               .withUniform("Projection", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline SHAPE_ADDITIVE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/shapes_add"))
         .withVertexShader("core/position_color")
         .withFragmentShader("core/position_color")
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
               .withUniform("Projection", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE)))
         .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
         .withCull(false)
         .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline SHAPE_ADDITIVE_NO_DEPTH = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/shapes_add_xray"))
         .withVertexShader("core/position_color")
         .withFragmentShader("core/position_color")
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
               .withUniform("Projection", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static ByteBuffer staging;
   public static int vertexCount;

   public static void begin() {
      if (staging == null) {
         staging = MemoryUtil.memAlloc(131072);
      }

      staging.clear();
      vertexCount = 0;
   }

   public static boolean hasCapacity(int verts) {
      return vertexCount + verts <= 8192;
   }

   public static void tri(float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, int argb) {
      tri(x1, y1, z1, argb, x2, y2, z2, argb, x3, y3, z3, argb);
   }

   public static void tri(float x1, float y1, float z1, int argb1, float x2, float y2, float z2, int argb2, float x3, float y3, float z3, int argb3) {
      if (vertexCount + 3 <= 8192) {
         putVertex(x1, y1, z1, argb1);
         putVertex(x2, y2, z2, argb2);
         putVertex(x3, y3, z3, argb3);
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

   public static void flushAdditive(boolean throughWalls) {
      flushWith(throughWalls ? SHAPE_ADDITIVE_NO_DEPTH : SHAPE_ADDITIVE);
   }

   public static void flush() {
      flushWith(SHAPE_PIPELINE);
   }

   public static void flush(boolean throughWalls) {
      flushWith(throughWalls ? SHAPE_PIPELINE_NO_DEPTH : SHAPE_PIPELINE);
   }

   public static void flushWith(RenderPipeline pipeline) {
      if (vertexCount != 0) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget target = mc.gameRenderer.mainRenderTarget();
         if (target == null) {
            staging.clear();
            vertexCount = 0;
         } else {
            staging.flip();
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(staging, 4L, 32);
            COLOR_MODULATOR.set(1.0F, 1.0F, 1.0F, 1.0F);
            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
               .writeTransform(new Matrix4f(RenderSystem.getModelViewStack()), new Vector4f(COLOR_MODULATOR), MODEL_OFFSET, TEXTURE_MATRIX);
            GpuTextureView colorTarget = RenderSystem.outputColorTextureOverride != null
               ? RenderSystem.outputColorTextureOverride
               : target.getColorTextureView();
            GpuTextureView depthTarget = RenderSystem.outputDepthTextureOverride != null
               ? RenderSystem.outputDepthTextureOverride
               : target.getDepthTextureView();
            RenderPass renderPass = encoder.createRenderPass(() -> "templar/shapes", colorTarget, Optional.empty(), depthTarget, OptionalDouble.empty());

            try {
               renderPass.setPipeline(pipeline);
               RenderSystem.bindDefaultUniforms(renderPass);
               renderPass.setUniform("DynamicTransforms", transforms);
               renderPass.setVertexBuffer(0, vertices);
               renderPass.draw(vertexCount, 1, 0, 0);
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

            staging.clear();
            vertexCount = 0;
         }
      }
   }
}
