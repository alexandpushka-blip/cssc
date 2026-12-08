package tech.templar.render;
import tech.templar.render.particle.Particle;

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
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

public final class RenderGlowingUtil {
   public static final int MAX_QUADS = 8192;
   public static final int VERTEX_STRIDE = 24;
   public static final int BUFFER_SIZE = 786432;
   public static final Identifier BLOOM = Identifier.fromNamespaceAndPath("crm", "textures/particle/bloom.png");
   public static final Vector4f COLOR_MODULATOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   public static final Vector3f MODEL_OFFSET = new Vector3f();
   public static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
   public static final Vector3f CAMERA_RIGHT = new Vector3f();
   public static final Vector3f CAMERA_UP = new Vector3f();
   public static final Vector3f CAMERA_FORWARD = new Vector3f();
   public static final RenderPipeline GLOW_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/particles"))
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
         .withPrimitiveTopology(PrimitiveTopology.QUADS)
         .build()
   );
   public static final RenderPipeline GLOW_PIPELINE_NO_DEPTH = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/particles_xray"))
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
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
         .withPrimitiveTopology(PrimitiveTopology.QUADS)
         .build()
   );
   public static ByteBuffer staging;
   public static int quadCount;
   public static ArrayList<Particle>[] bodyBuckets = emptyBuckets();
   public static float rightX;
   public static float rightY;
   public static float rightZ;
   public static float upX;
   public static float upY;
   public static float upZ;
   public static float forwardX;
   public static float forwardY;
   public static float forwardZ;
   public static double camX;
   public static double camY;
   public static double camZ;
   public static long frameTime;
   public static boolean cameraOverride;
   public static double overrideCamX;
   public static double overrideCamY;
   public static double overrideCamZ;

   @SafeVarargs
   public static void renderGlowing(float partialTicks, float bodyScale, List<Particle>... lists) {
      Particle.uploadPendingStyles();
      begin();
      List[] bodyDistanceSq = lists;
      int value = bodyDistanceSq.length;

      for (int styleIndex = 0; styleIndex < value; styleIndex++) {
         for (Particle particle : (List<Particle>) bodyDistanceSq[styleIndex]) {
            float alpha = particle.renderAlpha(partialTicks);
            if (!(alpha < 0.01F)) {
               double ix = particle.lerpX(partialTicks);
               double iy = particle.lerpY(partialTicks);
               double iz = particle.lerpZ(partialTicks);
               double dx = ix - camX;
               double dy = iy - camY;
               double dz = iz - camZ;
               double distSq = dx * dx + dy * dy + dz * dz;
               if (!(distSq > 2704.0)) {
                  float pulse = 1.0F + 0.1F * (float)Math.sin(frameTime * 0.008 + particle.seedPhase * 8.0F);
                  float base = Math.max(0.035F, particle.size * bodyScale) * pulse;
                  int color = particle.color;
                  if (distSq < 784.0 && alpha > 0.06F) {
                     emit(ix, iy, iz, base * 3.2F, particle.spin, withAlpha(color, alpha * 0.13F));
                  }

                  emit(ix, iy, iz, base * 1.8F, particle.spin, withAlpha(lift(color, 0.25F), alpha * 0.3F));
                  emit(ix, iy, iz, base * 0.45F, particle.spin, withAlpha(lift(color, 0.78F), alpha));
               }
            }
         }
      }

      flush(BLOOM);
      ensureBodyBuckets();
      double bodyDistanceSqx = 2704.0;
      List[] list = lists;
      int localValue = list.length;

      for (int value2 = 0; value2 < localValue; value2++) {
         for (Particle particle : (List<Particle>) list[value2]) {
            int style = particle.style;
            if (style >= 0 && style < bodyBuckets.length) {
               if (bodyDistanceSqx != Double.POSITIVE_INFINITY) {
                  double dx = particle.lerpX(partialTicks) - camX;
                  double dy = particle.lerpY(partialTicks) - camY;
                  double dz = particle.lerpZ(partialTicks) - camZ;
                  if (dx * dx + dy * dy + dz * dz > bodyDistanceSqx) {
                     continue;
                  }
               }

               bodyBuckets[style].add(particle);
            }
         }
      }

      for (int styleIndex = 0; styleIndex < bodyBuckets.length; styleIndex++) {
         ArrayList<Particle> bucket = bodyBuckets[styleIndex];
         boolean any = false;

         for (Particle particle : bucket) {
            float alpha = particle.renderAlpha(partialTicks);
            if (!(alpha < 0.01F)) {
               float pulse = 1.0F + 0.1F * (float)Math.sin(frameTime * 0.008 + particle.seedPhase * 8.0F);
               float base = Math.max(0.035F, particle.size * bodyScale) * pulse;
               emit(
                  particle.lerpX(partialTicks),
                  particle.lerpY(partialTicks),
                  particle.lerpZ(partialTicks),
                  base,
                  particle.spin,
                  particle.mixedColor(partialTicks, alpha * 0.92F)
               );
               any = true;
            }
         }

         if (any) {
            flush(Particle.STYLES[styleIndex]);
         }

         bucket.clear();
      }
   }

   public static ArrayList<Particle>[] emptyBuckets() {
      return new ArrayList[0];
   }

   public static void ensureBodyBuckets() {
      int styleCount = Particle.STYLES.length;
      if (bodyBuckets.length == styleCount) {
         for (ArrayList<Particle> bucket : bodyBuckets) {
            bucket.clear();
         }
      } else {
         ArrayList<Particle>[] resized = new ArrayList[styleCount];

         for (int i = 0; i < styleCount; i++) {
            resized[i] = new ArrayList<>();
         }

         bodyBuckets = resized;
      }
   }

   public static int withAlpha(int color, float alpha) {
      int a = Math.clamp((int)(alpha * 255.0F), 0, 255);
      return a << 24 | color & 16777215;
   }

   public static int lift(int color, float amount) {
      int r = (int)((color >> 16 & 0xFF) + (255 - (color >> 16 & 0xFF)) * amount);
      int g = (int)((color >> 8 & 0xFF) + (255 - (color >> 8 & 0xFF)) * amount);
      int b = (int)((color & 0xFF) + (255 - (color & 0xFF)) * amount);
      return r << 16 | g << 8 | b;
   }

   public static void glowPoint(double x, double y, double z, float half, int argb) {
      emit(x, y, z, half, 0.0F, argb);
   }

   public static void glowSprite(double x, double y, double z, float half, float spinDegrees, int argb) {
      emit(x, y, z, half, spinDegrees, argb);
   }

   public static void glowBeam(double x1, double y1, double z1, double x2, double y2, double z2, float halfWidth, int argb) {
      if (quadCount < 8192) {
         float ax1 = (float)(x1 - camX);
         float ay1 = (float)(y1 - camY);
         float az1 = (float)(z1 - camZ);
         float ax2 = (float)(x2 - camX);
         float ay2 = (float)(y2 - camY);
         float az2 = (float)(z2 - camZ);
         float midX = (ax1 + ax2) * 0.5F;
         float midY = (ay1 + ay2) * 0.5F;
         float midZ = (az1 + az2) * 0.5F;
         if (!(midX * forwardX + midY * forwardY + midZ * forwardZ < -4.0F)) {
            float dx = ax2 - ax1;
            float dy = ay2 - ay1;
            float dz = az2 - az1;
            float sx = dy * midZ - dz * midY;
            float sy = dz * midX - dx * midZ;
            float sz = dx * midY - dy * midX;
            float len = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (len < 1.0E-5F) {
               sx = rightX;
               sy = rightY;
               sz = rightZ;
            } else {
               sx /= len;
               sy /= len;
               sz /= len;
            }

            sx *= halfWidth;
            sy *= halfWidth;
            sz *= halfWidth;
            byte r = (byte)(argb >> 16 & 0xFF);
            byte g = (byte)(argb >> 8 & 0xFF);
            byte b = (byte)(argb & 0xFF);
            byte a = (byte)(argb >> 24 & 0xFF);
            putVertex(ax1 - sx, ay1 - sy, az1 - sz, 0.5F, 0.0F, r, g, b, a);
            putVertex(ax1 + sx, ay1 + sy, az1 + sz, 0.5F, 1.0F, r, g, b, a);
            putVertex(ax2 + sx, ay2 + sy, az2 + sz, 0.5F, 1.0F, r, g, b, a);
            putVertex(ax2 - sx, ay2 - sy, az2 - sz, 0.5F, 0.0F, r, g, b, a);
            quadCount++;
         }
      }
   }

   public static void glowBeamTapered(
      double x1, double y1, double z1, double x2, double y2, double z2, float halfWidth1, float halfWidth2, int argb1, int argb2
   ) {
      if (quadCount < 8192) {
         float ax1 = (float)(x1 - camX);
         float ay1 = (float)(y1 - camY);
         float az1 = (float)(z1 - camZ);
         float ax2 = (float)(x2 - camX);
         float ay2 = (float)(y2 - camY);
         float az2 = (float)(z2 - camZ);
         float p1 = ax1 * forwardX + ay1 * forwardY + az1 * forwardZ;
         float p2 = ax2 * forwardX + ay2 * forwardY + az2 * forwardZ;
         if (!(p1 < -0.5F) || !(p2 < -0.5F)) {
            float midX = (ax1 + ax2) * 0.5F;
            float midY = (ay1 + ay2) * 0.5F;
            float midZ = (az1 + az2) * 0.5F;
            float dx = ax2 - ax1;
            float dy = ay2 - ay1;
            float dz = az2 - az1;
            float sx = dy * midZ - dz * midY;
            float sy = dz * midX - dx * midZ;
            float sz = dx * midY - dy * midX;
            float len = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (len < 1.0E-5F) {
               sx = rightX;
               sy = rightY;
               sz = rightZ;
            } else {
               sx /= len;
               sy /= len;
               sz /= len;
            }

            byte r1 = (byte)(argb1 >> 16 & 0xFF);
            byte g1 = (byte)(argb1 >> 8 & 0xFF);
            byte b1 = (byte)(argb1 & 0xFF);
            byte a1 = (byte)(argb1 >> 24 & 0xFF);
            byte r2 = (byte)(argb2 >> 16 & 0xFF);
            byte g2 = (byte)(argb2 >> 8 & 0xFF);
            byte b2 = (byte)(argb2 & 0xFF);
            byte a2 = (byte)(argb2 >> 24 & 0xFF);
            putVertex(ax1 - sx * halfWidth1, ay1 - sy * halfWidth1, az1 - sz * halfWidth1, 0.5F, 0.0F, r1, g1, b1, a1);
            putVertex(ax1 + sx * halfWidth1, ay1 + sy * halfWidth1, az1 + sz * halfWidth1, 0.5F, 1.0F, r1, g1, b1, a1);
            putVertex(ax2 + sx * halfWidth2, ay2 + sy * halfWidth2, az2 + sz * halfWidth2, 0.5F, 1.0F, r2, g2, b2, a2);
            putVertex(ax2 - sx * halfWidth2, ay2 - sy * halfWidth2, az2 - sz * halfWidth2, 0.5F, 0.0F, r2, g2, b2, a2);
            quadCount++;
         }
      }
   }

   public static void begin() {
      if (staging == null) {
         staging = MemoryUtil.memAlloc(786432);
      }

      staging.clear();
      quadCount = 0;
      frameTime = System.currentTimeMillis();
      if (cameraOverride) {
         rightX = 1.0F;
         rightY = 0.0F;
         rightZ = 0.0F;
         upX = 0.0F;
         upY = 1.0F;
         upZ = 0.0F;
         forwardX = 0.0F;
         forwardY = 0.0F;
         forwardZ = -1.0F;
         camX = overrideCamX;
         camY = overrideCamY;
         camZ = overrideCamZ;
      } else {
         net.minecraft.client.Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
         Quaternionf rotation = camera.rotation();
         rotation.transform(CAMERA_RIGHT.set(1.0F, 0.0F, 0.0F));
         rotation.transform(CAMERA_UP.set(0.0F, 1.0F, 0.0F));
         rotation.transform(CAMERA_FORWARD.set(0.0F, 0.0F, -1.0F));
         rightX = CAMERA_RIGHT.x;
         rightY = CAMERA_RIGHT.y;
         rightZ = CAMERA_RIGHT.z;
         upX = CAMERA_UP.x;
         upY = CAMERA_UP.y;
         upZ = CAMERA_UP.z;
         forwardX = CAMERA_FORWARD.x;
         forwardY = CAMERA_FORWARD.y;
         forwardZ = CAMERA_FORWARD.z;
         Vec3 pos = camera.position();
         camX = pos.x;
         camY = pos.y;
         camZ = pos.z;
      }
   }

   public static void pushCameraOverride(double x, double y, double z) {
      cameraOverride = true;
      overrideCamX = x;
      overrideCamY = y;
      overrideCamZ = z;
   }

   public static void popCameraOverride() {
      cameraOverride = false;
   }

   public static void emit(double worldX, double worldY, double worldZ, float half, float spinDegrees, int argb) {
      if (quadCount < 8192) {
         float relX = (float)(worldX - camX);
         float relY = (float)(worldY - camY);
         float relZ = (float)(worldZ - camZ);
         if (!(relX * forwardX + relY * forwardY + relZ * forwardZ < -2.0F * half - 2.0F)) {
            float rad = spinDegrees * (float) (Math.PI / 180.0);
            float cos = (float)Math.cos(rad);
            float sin = (float)Math.sin(rad);
            float ax = (rightX * cos + upX * sin) * half;
            float ay = (rightY * cos + upY * sin) * half;
            float az = (rightZ * cos + upZ * sin) * half;
            float bx = (-rightX * sin + upX * cos) * half;
            float by = (-rightY * sin + upY * cos) * half;
            float bz = (-rightZ * sin + upZ * cos) * half;
            byte r = (byte)(argb >> 16 & 0xFF);
            byte g = (byte)(argb >> 8 & 0xFF);
            byte b = (byte)(argb & 0xFF);
            byte a = (byte)(argb >> 24 & 0xFF);
            putVertex(relX - ax + bx, relY - ay + by, relZ - az + bz, 0.0F, 1.0F, r, g, b, a);
            putVertex(relX + ax + bx, relY + ay + by, relZ + az + bz, 1.0F, 1.0F, r, g, b, a);
            putVertex(relX + ax - bx, relY + ay - by, relZ + az - bz, 1.0F, 0.0F, r, g, b, a);
            putVertex(relX - ax - bx, relY - ay - by, relZ - az - bz, 0.0F, 0.0F, r, g, b, a);
            quadCount++;
         }
      }
   }

   public static void putVertex(float x, float y, float z, float u, float v, byte r, byte g, byte b, byte a) {
      staging.putFloat(x).putFloat(y).putFloat(z).putFloat(u).putFloat(v).put(r).put(g).put(b).put(a);
   }

   public static void flatQuad(double worldX, double worldY, double worldZ, float half, float spinRadians, int argbLeft, int argbRight) {
      if (quadCount < 8192) {
         float relX = (float)(worldX - camX);
         float relY = (float)(worldY - camY);
         float relZ = (float)(worldZ - camZ);
         float cos = (float)Math.cos(spinRadians) * half;
         float sin = (float)Math.sin(spinRadians) * half;
         byte r1 = (byte)(argbLeft >> 16 & 0xFF);
         byte g1 = (byte)(argbLeft >> 8 & 0xFF);
         byte b1 = (byte)(argbLeft & 0xFF);
         byte a1 = (byte)(argbLeft >> 24 & 0xFF);
         byte r2 = (byte)(argbRight >> 16 & 0xFF);
         byte g2 = (byte)(argbRight >> 8 & 0xFF);
         byte b2 = (byte)(argbRight & 0xFF);
         byte a2 = (byte)(argbRight >> 24 & 0xFF);
         putVertex(relX - cos + sin, relY, relZ - sin - cos, 0.0F, 0.0F, r1, g1, b1, a1);
         putVertex(relX - cos - sin, relY, relZ - sin + cos, 0.0F, 1.0F, r1, g1, b1, a1);
         putVertex(relX + cos - sin, relY, relZ + sin + cos, 1.0F, 1.0F, r2, g2, b2, a2);
         putVertex(relX + cos + sin, relY, relZ + sin - cos, 1.0F, 0.0F, r2, g2, b2, a2);
         quadCount++;
      }
   }

   public static void flush(Identifier texture) {
      flush(texture, false);
   }

   public static void flush(Identifier texture, boolean throughWalls) {
      flush(texture, throughWalls ? GLOW_PIPELINE_NO_DEPTH : GLOW_PIPELINE);
   }

   private static void flush(Identifier texture, RenderPipeline pipeline) {
      if (quadCount != 0) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget target = mc.gameRenderer.mainRenderTarget();
         if (target == null) {
            staging.clear();
            quadCount = 0;
         } else {
            AbstractTexture sprite = mc.getTextureManager().getTexture(texture);
            staging.flip();
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(staging, 4L, 32);
            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
               .writeTransform(new Matrix4f(RenderSystem.getModelViewStack()), new Vector4f(COLOR_MODULATOR), MODEL_OFFSET, TEXTURE_MATRIX);
            int indexCount = quadCount * 6;
            AutoStorageIndexBuffer sequentialIndices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
            GpuBuffer indexBuffer = sequentialIndices.getBuffer(indexCount);
            GpuTextureView colorTarget = RenderSystem.outputColorTextureOverride != null
               ? RenderSystem.outputColorTextureOverride
               : target.getColorTextureView();
            GpuTextureView depthTarget = RenderSystem.outputDepthTextureOverride != null
               ? RenderSystem.outputDepthTextureOverride
               : target.getDepthTextureView();
            RenderPass renderPass = encoder.createRenderPass(() -> "templar/particles", colorTarget, Optional.empty(), depthTarget, OptionalDouble.empty());

            try {
               renderPass.setPipeline(pipeline);
               RenderSystem.bindDefaultUniforms(renderPass);
               renderPass.setUniform("DynamicTransforms", transforms);
               renderPass.bindTexture("Sampler0", sprite.getTextureView(), sprite.getSampler());
               renderPass.setVertexBuffer(0, vertices);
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

            staging.clear();
            quadCount = 0;
         }
      }
   }
}
