package tech.templar.util.render;
import tech.templar.util.world.Scan;
import tech.templar.util.world.ScanList;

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
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class CreateChannelUtil {
   public static final int MAX_SCANS = 12;
   public static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/scanworld");
   public static final int PARAMS_SIZE = new Std140SizeCalculator().putMat4f().putVec4().putVec4().putVec4().putVec4().putVec4().putVec4().get();
   public static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/scanworld"))
         .withVertexShader(SHADER)
         .withFragmentShader(SHADER)
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("DepthSampler").withUniform("ScanData", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final ScanList DEFAULT_CHANNEL = new ScanList();
   public static GpuBuffer dummyVertexBuffer;
   public static GpuBuffer paramsBuffer;
   public static boolean disabled;

   public static ScanList createChannel() {
      return new ScanList();
   }

   public static void startScan(Vec3 center) {
      startScan(DEFAULT_CHANNEL, center);
   }

   public static void startScan(ScanList channel, Vec3 center) {
      if (channel != null && center != null) {
         if (channel.scans.size() >= 12) {
            channel.scans.remove(0);
         }

         channel.scans.add(new Scan(center.x, center.y, center.z, System.currentTimeMillis()));
      }
   }

   public static void stopScan() {
      clear(DEFAULT_CHANNEL);
   }

   public static boolean hasScans() {
      return hasScans(DEFAULT_CHANNEL);
   }

   public static boolean hasScans(ScanList channel) {
      return channel != null && !channel.scans.isEmpty();
   }

   public static void clear() {
      clear(DEFAULT_CHANNEL);
   }

   public static void clear(ScanList channel) {
      if (channel != null) {
         channel.scans.clear();
      }
   }

   public static void render(Matrix4f invViewProj, int colorArgb, float durationSec, float bandWidth, float maxRadius, float fadeOutPortion) {
      render(DEFAULT_CHANNEL, invViewProj, colorArgb, colorArgb, durationSec, bandWidth, maxRadius, fadeOutPortion, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F);
   }

   public static void render(
      ScanList channel,
      Matrix4f invViewProj,
      int primaryArgb,
      int secondaryArgb,
      float durationSec,
      float bandWidth,
      float maxRadius,
      float fadeOutPortion,
      float brightness,
      float fillStrength,
      float glowStrength,
      float lineStrength,
      float shimmerStrength
   ) {
      if (!disabled && hasScans(channel)) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget main = mc.gameRenderer.mainRenderTarget();
         if (main != null && main.getColorTextureView() != null) {
            long now = System.currentTimeMillis();
            float safeDuration = Math.max(durationSec, 0.001F);
            float fadeStart = 1.0F - Math.max(0.01F, Math.min(fadeOutPortion, 0.95F));
            java.util.Iterator<Scan> it = channel.scans.iterator();

            while (it.hasNext()) {
               Scan s = it.next();
               if ((float)(now - s.start) / 1000.0F > safeDuration) {
                  it.remove();
               }
            }

            if (!channel.scans.isEmpty()) {
               try {
                  GpuTextureView depthView = UiFramebuffer.view();
                  if (depthView == null) {
                     return;
                  }

                  Vec3 cam = mc.gameRenderer.mainCamera().position();
                  float pr = (primaryArgb >> 16 & 0xFF) / 255.0F;
                  float pg = (primaryArgb >> 8 & 0xFF) / 255.0F;
                  float pb = (primaryArgb & 0xFF) / 255.0F;
                  float sr = (secondaryArgb >> 16 & 0xFF) / 255.0F;
                  float sg = (secondaryArgb >> 8 & 0xFF) / 255.0F;
                  float sb = (secondaryArgb & 0xFF) / 255.0F;
                  float mr = pr + (sr - pr) * 0.48F;
                  float mg = pg + (sg - pg) * 0.48F;
                  float mb = pb + (sb - pb) * 0.48F;
                  float hr = sr + (1.0F - sr) * 0.62F;
                  float hg = sg + (1.0F - sg) * 0.62F;
                  float hb = sb + (1.0F - sb) * 0.62F;
                  float safeBrightness = Math.max(0.0F, brightness);
                  float time = (float)(now % 1000000L) / 1000.0F;
                  GpuSampler nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);

                  for (Scan scan : channel.scans) {
                     float elapsed = (float)(now - scan.start) / 1000.0F;
                     float progress = elapsed / safeDuration;
                     float radius = progress * maxRadius;
                     float fade = 1.0F;
                     if (progress >= fadeStart) {
                        float t = (progress - fadeStart) / (1.0F - fadeStart);
                        t = Math.max(0.0F, Math.min(t, 1.0F));
                        fade = 1.0F - t;
                        fade *= fade;
                     }

                     float cx = (float)(scan.x - cam.x);
                     float cy = (float)(scan.y - cam.y);
                     float cz = (float)(scan.z - cam.z);
                     upload(
                        invViewProj,
                        cx,
                        cy,
                        cz,
                        radius,
                        bandWidth,
                        fade,
                        time,
                        Mth.clamp(shimmerStrength, 0.0F, 1.0F),
                        pr,
                        pg,
                        pb,
                        Mth.clamp(0.28F * fillStrength * safeBrightness, 0.0F, 1.0F),
                        mr,
                        mg,
                        mb,
                        Mth.clamp(0.38F * glowStrength * safeBrightness, 0.0F, 1.0F),
                        hr,
                        hg,
                        hb,
                        Mth.clamp(0.78F * glowStrength * safeBrightness, 0.0F, 1.0F),
                        hr,
                        hg,
                        hb,
                        Mth.clamp(0.62F * lineStrength * safeBrightness, 0.0F, 1.0F)
                     );
                     RenderPass pass = RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(() -> "templar/scanworld", main.getColorTextureView(), Optional.empty());

                     try {
                        pass.setPipeline(PIPELINE);
                        pass.setUniform("ScanData", paramsBuffer);
                        pass.bindTexture("DepthSampler", depthView, nearest);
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
               } catch (Throwable t) {
                  disabled = true;
                  t.printStackTrace();
               }
            }
         }
      }
   }

   public static void upload(
      Matrix4f invViewProj,
      float cx,
      float cy,
      float cz,
      float radius,
      float bandWidth,
      float fade,
      float time,
      float shimmer,
      float or,
      float og,
      float ob,
      float oa,
      float mr,
      float mg,
      float mb,
      float ma,
      float ir,
      float ig,
      float ib,
      float ia,
      float sr,
      float sg,
      float sb,
      float sa
   ) {
      if (paramsBuffer == null || paramsBuffer.isClosed()) {
         paramsBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar scanworld params", 136, PARAMS_SIZE);
      }

      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, PARAMS_SIZE)
            .putMat4f(invViewProj)
            .putVec4(cx, cy, cz, radius)
            .putVec4(or, og, ob, oa)
            .putVec4(mr, mg, mb, ma)
            .putVec4(ir, ig, ib, ia)
            .putVec4(sr, sg, sb, sa)
            .putVec4(bandWidth, fade, time, shimmer)
            .get();
         RenderSystem.getDevice().createCommandEncoder().writeToBuffer(paramsBuffer.slice(), data);
      } catch (Throwable throwable2) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable throwable3) {
               throwable2.addSuppressed(throwable3);
            }
         }

         throw throwable2;
      }

      if (stack != null) {
         stack.close();
      }
   }

   public static GpuBuffer dummyVertexBuffer() {
      if (dummyVertexBuffer != null && !dummyVertexBuffer.isClosed()) {
         return dummyVertexBuffer;
      }

      ByteBuffer data = MemoryUtil.memAlloc(4);
      data.putInt(0).flip();

      try {
         dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar scanworld dummy vertex", 32, data);
      } finally {
         MemoryUtil.memFree(data);
      }

      return dummyVertexBuffer;
   }
}
