package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.VertexFormat;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class Lightning implements AutoCloseable {
   public static final int MAX_SEGMENTS = 2048;
   public static final com.mojang.blaze3d.vertex.VertexFormat FORMAT = com.mojang.blaze3d.vertex.VertexFormat.builder(0)
      .addAttribute("Position", GpuFormat.RGB32_FLOAT)
      .addAttribute("Color", GpuFormat.RGBA8_UNORM)
      .addAttribute("Normal", GpuFormat.RGB32_FLOAT)
      .addAttribute("LineWidth", GpuFormat.R32_FLOAT)
      .build();
   public static final RenderPipeline DEPTH = linePipeline(true, false);
   public static final RenderPipeline XRAY = linePipeline(false, false);
   public static final RenderPipeline PREVIEW_DEPTH = linePipeline(true, true);
   public static final RenderPipeline PREVIEW_XRAY = linePipeline(false, true);
   public static final RenderPipeline BLUR = fullscreenPipeline("blur", false);
   public static final RenderPipeline COMPOSITE = fullscreenPipeline("composite", true);
   public ByteBuffer staging;
   public int segments;
   public float lightningTime;
   public TextureTarget capture;
   public TextureTarget blurA;
   public TextureTarget blurB;

   public static Identifier shader(String name) {
      return Identifier.fromNamespaceAndPath("templar", "core/target_lightning/" + name);
   }

   public static RenderPipeline linePipeline(boolean depth, boolean preview) {
      return RenderPipelines.register(
         RenderPipeline.builder(new Snippet[0])
            .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/target_lightning_" + (depth ? "depth" : "xray") + (preview ? "_preview" : "")))
            .withVertexShader(shader("line"))
            .withFragmentShader(shader("lightning"))
            .withBindGroupLayout(
               BindGroupLayout.builder()
                  .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                  .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                  .withUniform("LightningSettings", UniformType.UNIFORM_BUFFER)
                  .build()
            )
            .withColorTargetState(
               new ColorTargetState(
                  new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE, BlendFactor.ONE, preview ? BlendFactor.ONE_MINUS_SRC_ALPHA : BlendFactor.ZERO)
               )
            )
            .withDepthStencilState(depth ? Optional.of(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)) : Optional.empty())
            .withCull(false)
            .withVertexBinding(0, FORMAT)
            .withPrimitiveTopology(PrimitiveTopology.LINES)
            .build()
      );
   }

   public static RenderPipeline fullscreenPipeline(String name, boolean composite) {
      Builder builder = RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/target_lightning_" + name))
         .withVertexShader(shader("fullscreen"))
         .withFragmentShader(shader(name))
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler0").withUniform("LightningSettings", UniformType.UNIFORM_BUFFER).build())
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES);
      if (composite) {
         builder.withColorTargetState(
            new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA))
         );
      } else {
         builder.withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)));
      }

      return RenderPipelines.register(builder.build());
   }

   public void render(
      double x, double y, double z, float height, float width, Vec3 camera, float dt, float alpha, int color, boolean throughWalls, Matrix4fc previewProjection
   ) {
      RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      if (main != null && !(alpha <= 0.007843138F)) {
         GpuTextureView output = RenderSystem.outputColorTextureOverride != null ? RenderSystem.outputColorTextureOverride : main.getColorTextureView();
         GpuTextureView depth = RenderSystem.outputDepthTextureOverride != null ? RenderSystem.outputDepthTextureOverride : main.getDepthTextureView();
         if (output != null) {
            this.lightningTime = this.lightningTime + Mth.clamp(dt, 0.0F, 0.05F);
            float rx = (float)(x - camera.x);
            float ry = (float)(y - camera.y);
            float rz = (float)(z - camera.z);
            float boltRadius = width * 0.75F + 0.16F;
            GpuBufferSlice captureVertices = this.buildBolts(rx, ry, rz, height, boltRadius, color, alpha, 10.0F, 1.0F);
            if (captureVertices != null) {
               int w = output.getWidth(0);
               int h = output.getHeight(0);
               this.ensureTargets(w, h);
               CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
               GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
                  .writeTransform(new Matrix4f(RenderSystem.getModelViewStack()), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
               RenderPipeline pipeline = !throughWalls && depth != null ? DEPTH : XRAY;
               encoder.clearColorTexture(this.capture.getColorTexture(), new Vector4f(0.0F));
               this.drawLines(pipeline, captureVertices, transforms, this.capture.getColorTextureView(), depth, w, h);
               double distance = Math.sqrt(rx * rx + (ry + height * 0.5F) * (ry + height * 0.5F) + rz * rz);
               float pixelsPerBlock;
               if (previewProjection != null) {
                  Matrix4f projected = new Matrix4f(previewProjection).mul(RenderSystem.getModelViewStack());
                  pixelsPerBlock = (float)Math.sqrt(projected.m01() * projected.m01() + projected.m11() * projected.m11() + projected.m21() * projected.m21())
                     * h
                     * 0.5F;
               } else {
                  pixelsPerBlock = (float)(OnRenderUtil.projectionScaleY() * h / (2.0 * Math.max(distance, 0.5)));
               }

               float radius = Mth.clamp(0.085F * pixelsPerBlock, 1.0F, 36.0F);
               this.fullscreen(BLUR, this.blurB.getColorTextureView(), this.capture.getColorTextureView(), radius, alpha);
               this.fullscreen(BLUR, this.blurA.getColorTextureView(), this.blurB.getColorTextureView(), -radius / 2.0F, alpha);
               this.fullscreen(COMPOSITE, output, this.blurA.getColorTextureView(), 0.0F, alpha);
               RenderPipeline outputPipeline = previewProjection == null ? pipeline : (!throughWalls && depth != null ? PREVIEW_DEPTH : PREVIEW_XRAY);
               GpuBufferSlice haloVertices = this.buildBolts(rx, ry, rz, height, boltRadius, color, alpha, 22.0F, 0.4F);
               this.drawLines(outputPipeline, haloVertices, transforms, output, depth, w, h);
               GpuBufferSlice coreVertices = this.buildBolts(rx, ry, rz, height, boltRadius, color, alpha, 9.0F, 1.0F);
               this.drawLines(outputPipeline, coreVertices, transforms, output, depth, w, h);
            }
         }
      }
   }

   public GpuBufferSlice buildBolts(float x, float y, float z, float height, float radius, int color, float alpha, float width, float layerAlpha) {
      if (this.staging == null) {
         this.staging = MemoryUtil.memAlloc(262144);
      }

      this.staging.clear();
      this.segments = 0;
      this.buildLightningBolts(x, y, height, z, radius, color, alpha, width, layerAlpha);
      if (this.segments == 0) {
         return null;
      }

      this.staging.flip();
      return RenderSystem.getDevice().createCommandEncoder().transientMemory().uploadGpu(this.staging, 4L, 32);
   }

   public void drawLines(RenderPipeline pipeline, GpuBufferSlice vertices, GpuBufferSlice transforms, GpuTextureView color, GpuTextureView depth, int w, int h) {
      if (vertices != null) {
         int count = this.segments * 6;
         AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.LINES);
         GpuBuffer indexBuffer = indices.getBuffer(count);
         GpuBufferSlice parameters = settings(w, h, 1.0F, 1.0F);
         RenderPass pass = RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(() -> "templar/target_lightning", color, Optional.empty(), depth, OptionalDouble.empty());

         try {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setUniform("LightningSettings", parameters);
            pass.setVertexBuffer(0, vertices);
            pass.setIndexBuffer(indexBuffer, indices.type());
            pass.drawIndexed(count, 1, 0, 0, 0);
         } catch (Throwable throwable) {
            if (pass != null) {
               try {
                  pass.close();
               } catch (Throwable localThrowable) {
                  throwable.addSuppressed(localThrowable);
               }
            }

            throw throwable;
         }

         if (pass != null) {
            pass.close();
         }
      }
   }

   public void fullscreen(RenderPipeline pipeline, GpuTextureView output, GpuTextureView input, float radius, float alpha) {
      GpuBufferSlice parameters = settings(output.getWidth(0), output.getHeight(0), radius, alpha);
      RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "templar/target_lightning_bloom", output, Optional.empty());

      try {
         pass.setPipeline(pipeline);
         pass.setUniform("LightningSettings", parameters);
         pass.bindTexture("Sampler0", input, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         pass.draw(6, 1, 0, 0);
      } catch (Throwable throwable) {
         if (pass != null) {
            try {
               pass.close();
            } catch (Throwable localThrowable) {
               throwable.addSuppressed(localThrowable);
            }
         }

         throw throwable;
      }

      if (pass != null) {
         pass.close();
      }
   }

   public static GpuBufferSlice settings(float w, float h, float width, float alpha) {
      MemoryStack stack = MemoryStack.stackPush();

      GpuBufferSlice gpuBufferSlice;
      try {
         ByteBuffer data = stack.malloc(16);
         data.putFloat(w).putFloat(h).putFloat(width).putFloat(alpha).flip();
         gpuBufferSlice = RenderSystem.getDevice()
            .createCommandEncoder()
            .transientMemory()
            .uploadGpu(data, RenderSystem.getDevice().getDeviceInfo().limits().minUniformOffsetAlignment(), 128);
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

      return gpuBufferSlice;
   }

   public void ensureTargets(int w, int h) {
      this.capture = resize(this.capture, "templar_lightning_capture", w, h);
      this.blurA = resize(this.blurA, "templar_lightning_blur_a", Math.max(1, w / 2), Math.max(1, h / 2));
      this.blurB = resize(this.blurB, "templar_lightning_blur_b", Math.max(1, w / 2), Math.max(1, h / 2));
   }

   public static TextureTarget resize(TextureTarget target, String name, int w, int h) {
      if (target == null) {
         return new TextureTarget(name, w, h, false, GpuFormat.RGBA8_UNORM);
      }

      if (target.width != w || target.height != h) {
         target.resize(w, h);
      }

      return target;
   }

   public void reset() {
      this.lightningTime = 0.0F;
   }

   @Override
   public void close() {
      this.reset();
      if (this.capture != null) {
         this.capture.destroyBuffers();
         this.capture = null;
      }

      if (this.blurA != null) {
         this.blurA.destroyBuffers();
         this.blurA = null;
      }

      if (this.blurB != null) {
         this.blurB.destroyBuffers();
         this.blurB = null;
      }

      if (this.staging != null) {
         MemoryUtil.memFree(this.staging);
         this.staging = null;
      }
   }

   public void emitLine(float x1, float y1, float z1, float x2, float y2, float z2, int color1, int color2, float width) {
      float dx = x2 - x1;
      float dy = y2 - y1;
      float dz = z2 - z1;
      float length = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (!(length < 1.0E-5F) && this.segments < 2048) {
         dx /= length;
         dy /= length;
         dz /= length;

         for (int i = 0; i < 4; i++) {
            int color = i < 2 ? color1 : color2;
            this.staging
               .putFloat(i < 2 ? x1 : x2)
               .putFloat(i < 2 ? y1 : y2)
               .putFloat(i < 2 ? z1 : z2)
               .put((byte)(color >> 16))
               .put((byte)(color >> 8))
               .put((byte)color)
               .put((byte)(color >>> 24))
               .putFloat(dx)
               .putFloat(dy)
               .putFloat(dz)
               .putFloat(width);
         }

         this.segments++;
      }
   }

   public static int multiplyAlpha(int color, float factor) {
      return Mth.clamp(Math.round((color >>> 24) * factor), 0, 255) << 24 | color & 16777215;
   }

   public void buildLightningBolts(float originX, float baseY, float height, float originZ, float radius, int color, float alpha, float width, float layerAlpha) {
      float noiseTime = this.lightningTime * 6.0F;
      int noiseFrame = (int)noiseTime;
      float noiseBlend = noiseTime - noiseFrame;

      for (int bolt = 0; bolt < 3; bolt++) {
         float cycleTime = this.lightningTime * 1.3F + bolt / 3.0F;
         int cycle = (int)Math.floor(cycleTime);
         float phase = cycleTime - cycle;
         float fadeIn = Mth.clamp(phase / 0.08F, 0.0F, 1.0F);
         float fadeOut = 1.0F - Mth.clamp((phase - 0.42F) / 0.3F, 0.0F, 1.0F);
         float flicker = Mth.clamp(0.55F + 0.45F * smoothNoise(bolt, 900, 0, noiseFrame, noiseBlend), 0.0F, 1.0F);
         float visibility = fadeIn * fadeOut * flicker;
         if (!(visibility <= 0.01F)) {
            float boltAlpha = alpha * visibility * layerAlpha;
            float rotation = this.lightningTime * 0.9F;
            float bob = height * 0.16F * (float)Math.sin(this.lightningTime * 1.7F + bolt * 2.1F);
            float startAngle = hashNoise(bolt, 11, cycle) * (float) Math.PI;
            float turns = 0.6F + 0.5F * Math.abs(hashNoise(bolt, 12, cycle));
            float direction = hashNoise(bolt, 13, cycle) >= 0.0F ? 1.0F : -1.0F;
            float top = baseY + height * (0.85F + 0.05F * hashNoise(bolt, 14, cycle));
            float drop = height * 0.67F;
            float boltRadius = radius * (1.0F + 0.12F * hashNoise(bolt, 15, cycle));
            float previousX = 0.0F;
            float previousY = 0.0F;
            float previousZ = 0.0F;

            for (int anchor = 0; anchor <= 3; anchor++) {
               float progress = anchor / 3.0F;
               float angle = startAngle + rotation + direction * turns * (float) (Math.PI * 2) * progress;
               float x = originX + (float)Math.cos(angle) * boltRadius;
               float z = originZ + (float)Math.sin(angle) * boltRadius;
               float y = top - drop * progress + bob;
               if (anchor > 0) {
                  int seed = (bolt * 131 + anchor) * 17 + cycle * 101 | 1;
                  this.buildBoltSegment(previousX, previousY, previousZ, x, y, z, 4, width, boltAlpha, boltAlpha, color, seed, 0, noiseFrame, noiseBlend);
               }

               previousX = x;
               previousY = y;
               previousZ = z;
            }
         }
      }
   }

   public void buildBoltSegment(
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      int depth,
      float width,
      float alpha1,
      float alpha2,
      int color,
      int seed,
      int branchDepth,
      int noiseFrame,
      float noiseBlend
   ) {
      float dx = x2 - x1;
      float dy = y2 - y1;
      float dz = z2 - z1;
      float length = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (depth > 0 && !(length < 1.0E-4F)) {
         float dirX = dx / length;
         float dirY = dy / length;
         float dirZ = dz / length;
         float refX = Math.abs(dirY) < 0.9F ? 0.0F : 1.0F;
         float refY = Math.abs(dirY) < 0.9F ? 1.0F : 0.0F;
         float crossX = -dirZ * refY;
         float crossY = dirZ * refX;
         float crossZ = dirX * refY - dirY * refX;
         float crossLength = (float)Math.sqrt(crossX * crossX + crossY * crossY + crossZ * crossZ);
         if (crossLength < 1.0E-5F) {
            crossLength = 1.0F;
         }

         float sideX = crossX / crossLength;
         float sideY = crossY / crossLength;
         float sideZ = crossZ / crossLength;
         float upX = dirY * sideZ - dirZ * sideY;
         float upY = dirZ * sideX - dirX * sideZ;
         float upZ = dirX * sideY - dirY * sideX;
         float offsetA = smoothNoise(seed, 0, 0, noiseFrame, noiseBlend);
         float offsetB = smoothNoise(seed, 1, 0, noiseFrame, noiseBlend);
         float jitter = length * 0.3F;
         float midX = (x1 + x2) * 0.5F + (sideX * offsetA + upX * offsetB) * jitter;
         float midY = (y1 + y2) * 0.5F + (sideY * offsetA + upY * offsetB) * jitter;
         float midZ = (z1 + z2) * 0.5F + (sideZ * offsetA + upZ * offsetB) * jitter;
         float midAlpha = (alpha1 + alpha2) * 0.5F;
         this.buildBoltSegment(x1, y1, z1, midX, midY, midZ, depth - 1, width, alpha1, midAlpha, color, seed * 2 + 7, branchDepth, noiseFrame, noiseBlend);
         this.buildBoltSegment(midX, midY, midZ, x2, y2, z2, depth - 1, width, midAlpha, alpha2, color, seed * 2 + 9, branchDepth, noiseFrame, noiseBlend);
         if (branchDepth < 2 && depth >= 2 && smoothNoise(seed, 2, 0, noiseFrame, noiseBlend) > 0.45F) {
            float branchA = smoothNoise(seed, 3, 0, noiseFrame, noiseBlend);
            float branchB = smoothNoise(seed, 4, 0, noiseFrame, noiseBlend);
            float branchX = dirX * 0.4F + sideX * branchA + upX * branchB;
            float branchY = dirY * 0.4F + sideY * branchA + upY * branchB;
            float branchZ = dirZ * 0.4F + sideZ * branchA + upZ * branchB;
            float branchLength = (float)Math.sqrt(branchX * branchX + branchY * branchY + branchZ * branchZ);
            if (branchLength < 1.0E-5F) {
               branchLength = 1.0F;
            }

            float branchScale = length * 0.75F;
            this.buildBoltSegment(
               midX,
               midY,
               midZ,
               midX + branchX / branchLength * branchScale,
               midY + branchY / branchLength * branchScale,
               midZ + branchZ / branchLength * branchScale,
               Math.min(depth - 1, 3),
               width * 0.55F,
               midAlpha * 0.7F,
               0.0F,
               color,
               seed * 3 + 13,
               branchDepth + 1,
               noiseFrame,
               noiseBlend
            );
         }
      } else {
         this.emitLine(x1, y1, z1, x2, y2, z2, multiplyAlpha(color, alpha1), multiplyAlpha(color, alpha2), width);
      }
   }

   public static float smoothNoise(int seed, int channel, int octave, int frame, float blend) {
      float current = hashNoise(seed, channel, frame * 4 + octave);
      float next = hashNoise(seed, channel, (frame + 1) * 4 + octave);
      float t = blend * blend * (3.0F - 2.0F * blend);
      return current + (next - current) * t;
   }

   public static float hashNoise(int seed, int channel, int frame) {
      int hash = seed * 374761393 + channel * 668265263 + frame * 1274126177;
      int mixed = (hash ^ hash >>> 13) * 1274126177;
      int value = mixed ^ mixed >>> 16;
      return (value & 65535) / 32768.0F - 1.0F;
   }
}
