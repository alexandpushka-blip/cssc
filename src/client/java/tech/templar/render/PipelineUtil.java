package tech.templar.render;
import tech.templar.util.io.ShutdownUtil;
import tech.templar.world.Block;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class PipelineUtil {
   public static final int STRIDE = 24;
   public static final int CAPACITY = 864;
   public static final int PARAMS_SIZE = 64;
   public static final float PADDING = 0.16F;
   public static final Vector4f WHITE = new Vector4f(1.0F);
   public static final Vector3f OFFSET = new Vector3f();
   public static final Matrix4f TEXTURE = new Matrix4f();
   public static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/blockoverlay_surface");
   public static final RenderPipeline PIPELINE = pipeline(0);
   public static final RenderPipeline PATTERN_PIPELINE = pipeline(1);
   public static final RenderPipeline GLOW_PIPELINE = pipeline(2);
   public static ByteBuffer staging;
   public static GpuBuffer parameters;
   public static int vertices;
   public static float aspectU;
   public static float aspectV;
   public static boolean lifecycleRegistered;

   public static RenderPipeline pipeline(int kind) {
      boolean glow = kind == 2;
      Builder builder = RenderPipeline.builder(new Snippet[0])
         .withLocation(
            Identifier.fromNamespaceAndPath(
               "templar", glow ? "pipeline/blockoverlay_glow" : (kind == 1 ? "pipeline/blockoverlay_pattern" : "pipeline/blockoverlay_surface")
            )
         )
         .withVertexShader(SHADER)
         .withFragmentShader(SHADER)
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
               .withUniform("Projection", UniformType.UNIFORM_BUFFER)
               .withUniform("OverlayParams", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(glow ? new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE) : BlendFunction.TRANSLUCENT))
         .withDepthStencilState(glow ? Optional.empty() : Optional.of(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)))
         .withCull(false)
         .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES);
      if (glow) {
         builder.withShaderDefine("OVERLAY_GLOW");
      }

      if (kind == 1) {
         builder.withShaderDefine("OVERLAY_PATTERN");
      }

      return RenderPipelines.register(builder.build());
   }

   public static void initialize() {
      if (!lifecycleRegistered) {
         lifecycleRegistered = true;
         ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> shutdown());
      }
   }

   public static void begin() {
      RenderSystem.assertOnRenderThread();
      if (staging == null) {
         staging = MemoryUtil.memAlloc(864);
      }

      staging.clear();
      vertices = 0;
   }

   public static void face(double[] q, Vec3 camera, float alpha, boolean padded) {
      double uLength = Math.sqrt(square(q[3] - q[0]) + square(q[4] - q[1]) + square(q[5] - q[2]));
      double vLength = Math.sqrt(square(q[9] - q[0]) + square(q[10] - q[1]) + square(q[11] - q[2]));
      if (!(uLength < 1.0E-6) && !(vLength < 1.0E-6)) {
         double longest = Math.max(uLength, vLength);
         aspectU = Math.max(1, Math.round((float)(uLength / longest * 255.0))) / 255.0F;
         aspectV = Math.max(1, Math.round((float)(vLength / longest * 255.0))) / 255.0F;
         float padU = padded ? 0.16F / aspectU : 0.0F;
         float padV = padded ? 0.16F / aspectV : 0.0F;
         if (vertices + 6 > 36) {
            throw new IllegalStateException("Block overlay face capacity exceeded");
         }

         vertex(q, camera, -padU, -padV, alpha);
         vertex(q, camera, 1.0F + padU, -padV, alpha);
         vertex(q, camera, 1.0F + padU, 1.0F + padV, alpha);
         vertex(q, camera, -padU, -padV, alpha);
         vertex(q, camera, 1.0F + padU, 1.0F + padV, alpha);
         vertex(q, camera, -padU, 1.0F + padV, alpha);
         vertices += 6;
      }
   }

   public static double square(double x) {
      return x * x;
   }

   public static void vertex(double[] q, Vec3 camera, float u, float v, float alpha) {
      if ((u == 0.0F || u == 1.0F) && (v == 0.0F || v == 1.0F)) {
         int i = v == 0.0F ? (u == 0.0F ? 0 : 3) : (u == 0.0F ? 9 : 6);
         staging.putFloat((float)(q[i] - camera.x)).putFloat((float)(q[i + 1] - camera.y)).putFloat((float)(q[i + 2] - camera.z));
      } else {
         staging.putFloat((float)(q[0] + (q[3] - q[0]) * u + (q[9] - q[0]) * v - camera.x))
            .putFloat((float)(q[1] + (q[4] - q[1]) * u + (q[10] - q[1]) * v - camera.y))
            .putFloat((float)(q[2] + (q[5] - q[2]) * u + (q[11] - q[2]) * v - camera.z));
      }

      staging.putFloat(u)
         .putFloat(v)
         .put((byte)Math.round(aspectU * 255.0F))
         .put((byte)Math.round(aspectV * 255.0F))
         .put((byte)-1)
         .put((byte)Math.clamp((int)(alpha * 255.0F), 0, 255));
   }

   public static void flush(
      int primary,
      int secondary,
      int style,
      float time,
      float scale,
      float fill,
      float width,
      float glow,
      float cornerLength,
      float centerX,
      float centerY,
      float centerZ
   ) {
      if (vertices != 0) {
         RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
         if (target == null) {
            vertices = 0;
         } else {
            staging.flip();
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            GpuBufferSlice vertexSlice = encoder.transientMemory().uploadGpu(staging, 4L, 32);
            if (parameters == null || parameters.isClosed()) {
               parameters = RenderSystem.getDevice().createBuffer(() -> "Block overlay settings", 136, 64L);
            }

            MemoryStack stack = MemoryStack.stackPush();

            try {
               ByteBuffer data = Std140Builder.onStack(stack, 64)
                  .putVec4((primary >> 16 & 0xFF) / 255.0F, (primary >> 8 & 0xFF) / 255.0F, (primary & 0xFF) / 255.0F, fill)
                  .putVec4((secondary >> 16 & 0xFF) / 255.0F, (secondary >> 8 & 0xFF) / 255.0F, (secondary & 0xFF) / 255.0F, glow)
                  .putVec4(time, scale, style, width)
                  .putVec4(cornerLength, centerX, centerY, centerZ)
                  .get();
               encoder.writeToBuffer(parameters.slice(), data);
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
               .writeTransform(new Matrix4f(RenderSystem.getModelViewStack()), WHITE, OFFSET, TEXTURE);

            try {
               RenderPass pass = encoder.createRenderPass(
                  () -> "templar/blockoverlay_surface", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty()
               );

               try {
                  pass.setPipeline(style < 5 ? PATTERN_PIPELINE : PIPELINE);
                  RenderSystem.bindDefaultUniforms(pass);
                  pass.setUniform("DynamicTransforms", transforms);
                  pass.setUniform("OverlayParams", parameters);
                  pass.setVertexBuffer(0, vertexSlice);
                  pass.draw(vertices, 1, 0, 0);
                  if (style >= 5 && glow > 0.0F) {
                     pass.setPipeline(GLOW_PIPELINE);
                     RenderSystem.bindDefaultUniforms(pass);
                     pass.setUniform("DynamicTransforms", transforms);
                     pass.setUniform("OverlayParams", parameters);
                     pass.setVertexBuffer(0, vertexSlice);
                     pass.draw(vertices, 1, 0, 0);
                  }
               } catch (Throwable throwable2) {
                  if (pass != null) {
                     try {
                        pass.close();
                     } catch (Throwable throwable3) {
                        throwable2.addSuppressed(throwable3);
                     }
                  }

                  throw throwable2;
               }

               if (pass != null) {
                  pass.close();
               }
            } finally {
               vertices = 0;
               staging.clear();
            }
         }
      }
   }

   public static void shutdown() {
      ShutdownUtil.shutdown();
      if (parameters != null) {
         parameters.close();
         parameters = null;
      }

      if (staging != null) {
         MemoryUtil.memFree(staging);
         staging = null;
      }

      vertices = 0;
   }
}
