package tech.templar.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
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
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

public final class TexturedShapeBatch {
   public static final int MAX_VERTICES = 8192;
   public static final int VERTEX_STRIDE = 24;
   public static final int BUFFER_SIZE = 196608;
   public static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   public static final Vector3f MODEL_OFFSET = new Vector3f();
   public static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   public static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/textured_shapes"))
         .withVertexShader("core/position_tex_color")
         .withFragmentShader("core/position_tex_color")
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withSampler("Sampler0")
               .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
               .withUniform("Projection", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
         .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
         .withCull(false)
         .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline ADDITIVE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/textured_shapes_add"))
         .withVertexShader("core/position_tex_color")
         .withFragmentShader("core/position_tex_color")
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withSampler("Sampler0")
               .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
               .withUniform("Projection", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE)))
         .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
         .withCull(false)
         .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static GpuBuffer vertexBuffer;
   public static ByteBuffer staging;
   public static int vertexCount;

   public static void begin() {
      if (staging == null) {
         staging = MemoryUtil.memAlloc(196608);
      }

      staging.clear();
      vertexCount = 0;
   }

   public static void quad(
      float x1,
      float y1,
      float z1,
      float u1,
      float v1,
      int c1,
      float x2,
      float y2,
      float z2,
      float u2,
      float v2,
      int c2,
      float x3,
      float y3,
      float z3,
      float u3,
      float v3,
      int c3,
      float x4,
      float y4,
      float z4,
      float u4,
      float v4,
      int c4
   ) {
      if (vertexCount + 6 <= 8192) {
         putVertex(x1, y1, z1, u1, v1, c1);
         putVertex(x2, y2, z2, u2, v2, c2);
         putVertex(x3, y3, z3, u3, v3, c3);
         putVertex(x1, y1, z1, u1, v1, c1);
         putVertex(x3, y3, z3, u3, v3, c3);
         putVertex(x4, y4, z4, u4, v4, c4);
         vertexCount += 6;
      }
   }

   public static void putVertex(float x, float y, float z, float u, float v, int argb) {
      staging.putFloat(x)
         .putFloat(y)
         .putFloat(z)
         .putFloat(u)
         .putFloat(v)
         .put((byte)(argb >> 16 & 0xFF))
         .put((byte)(argb >> 8 & 0xFF))
         .put((byte)(argb & 0xFF))
         .put((byte)(argb >> 24 & 0xFF));
   }

   public static void flush(Identifier texture) {
      flushWith(PIPELINE, texture);
   }

   public static void flushAdditive(Identifier texture) {
      flushWith(ADDITIVE, texture);
   }

   public static void flushWith(RenderPipeline pipeline, Identifier texture) {
      if (vertexCount != 0) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget target = mc.gameRenderer.mainRenderTarget();
         if (target == null) {
            staging.clear();
            vertexCount = 0;
         } else {
            AbstractTexture sprite = mc.getTextureManager().getTexture(texture);
            staging.flip();
            if (vertexBuffer == null || vertexBuffer.isClosed()) {
               vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar textured shapes vertices", 40, 196608L);
            }

            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(vertexBuffer.slice(0L, staging.remaining()), staging);
            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
               .writeTransform(new Matrix4f(RenderSystem.getModelViewStack()), new Vector4f(COLOR_MODULATOR), MODEL_OFFSET, TEXTURE_MATRIX);
            RenderPass renderPass = RenderSystem.getDevice()
               .createCommandEncoder()
               .createRenderPass(
                  () -> "templar/textured_shapes", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty()
               );

            try {
               renderPass.setPipeline(pipeline);
               RenderSystem.bindDefaultUniforms(renderPass);
               renderPass.setUniform("DynamicTransforms", transforms);
               renderPass.bindTexture("Sampler0", sprite.getTextureView(), sprite.getSampler());
               renderPass.setVertexBuffer(0, vertexBuffer.slice());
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
