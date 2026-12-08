package tech.templar.util.render;
import tech.templar.util.world.Burn;
import tech.templar.render.BagarukiGlassRenderer;
import tech.templar.render.BlurSettings;
import tech.templar.render.Outline;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import org.lwjgl.system.MemoryUtil;

public final class CaptureBeforeUtil {
   public static final Kawase kawase = new Kawase();
   public static final BagarukiGlassRenderer glass = new BagarukiGlassRenderer();
   public static final Outline outline = new Outline();
   public static final Burn burn = new Burn();
   public static GpuTexture beforeColor;
   public static GpuTextureView beforeColorView;
   public static GpuBuffer dummy;
   public static int lastW;
   public static int lastH;
   public static boolean capturing;
   public static boolean disabled;

   public static void captureBefore() {
      if (!disabled) {
         RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
         if (main != null && main.getColorTexture() != null) {
            ensure(main.width, main.height);
            CommandEncoder enc = RenderSystem.getDevice().createCommandEncoder();
            enc.copyTextureToTexture(main.getColorTexture(), beforeColor, 0, 0, 0, 0, 0, lastW, lastH);
            capturing = true;
         }
      }
   }

   public static void renderAfter(BlurSettings p, GpuTextureView handView) {
      if (!disabled && capturing) {
         capturing = false;
         RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
         if (main != null && main.getColorTextureView() != null && handView != null) {
            try {
               CommandEncoder enc = RenderSystem.getDevice().createCommandEncoder();
               GpuBuffer d = null;
               GpuTextureView maskView = handView;
               GpuTextureView blurView = beforeColorView;
               if (p.blurEnabled) {
                  int iters = Math.max(1, Math.min(8, p.blurIterations));
                  float offset = Math.max(0.5F, p.blurRadius);
                  GpuTextureView blurred = kawase.blur(enc, d, beforeColorView, lastW, lastH, iters, offset);
                  if (blurred != null) {
                     blurView = blurred;
                  }
               } else {
                  kawase.close();
               }

               float time = (float)(System.currentTimeMillis() % 100000L) / 1000.0F;
               float ice = p.iceEnabled ? p.iceIntensity : 0.0F;
               float smoke = p.iceEnabled ? p.smokeAmount : 0.0F;
               float edgeGlowForGlass = p.outlineEnabled ? p.outlineStrength : 0.0F;
               if (!p.blurEnabled && !(ice > 0.001F) && !(p.tintIntensity > 0.001F)) {
                  glass.close();
               } else {
                  glass.render(
                     enc,
                     d,
                     main.getColorTextureView(),
                     beforeColorView,
                     blurView,
                     maskView,
                     lastW,
                     lastH,
                     p.saturation,
                     p.reflect,
                     p.tintColor,
                     p.blurEnabled ? p.tintIntensity : p.tintIntensity * 0.5F,
                     edgeGlowForGlass,
                     p.edgeSoftness,
                     time,
                     ice,
                     Math.max(1.0F, p.frostScale),
                     p.crackIntensity,
                     smoke,
                     p.smokeScale,
                     p.smokeSpeed,
                     p.smokeReach
                  );
               }

               if (p.outlineEnabled && p.outlineStrength > 0.001F) {
                  float period = Math.max(0.05F, p.shimmerPeriod);
                  float shimmerT = (float)(System.currentTimeMillis() % (long)(period * 1000.0F)) / (period * 1000.0F);
                  float widthPx = 2.2F + p.edgeSoftness * 0.12F;
                  outline.render(
                     enc,
                     d,
                     main.getColorTextureView(),
                     maskView,
                     beforeColorView,
                     lastW,
                     lastH,
                     p.outlineColor,
                     p.outlineStrength * 2.4F,
                     widthPx,
                     p.shimmer,
                     p.shimmerWidth,
                     shimmerT,
                     1.6F,
                     2.2F
                  );
               } else {
                  outline.close();
               }

               if (!p.fireEnabled || !(p.fireIntensity > 0.001F) && !(p.fireTrail > 0.001F)) {
                  burn.close();
               } else {
                  burn.render(
                     enc,
                     d,
                     main.getColorTextureView(),
                     handView,
                     maskView,
                     lastW,
                     lastH,
                     time,
                     p.fireIntensity,
                     p.fireRadius,
                     p.fireSpeed,
                     p.fireHeight,
                     p.fireSpeed,
                     p.fireTrail,
                     p.fireDecay,
                     p.fireBurnThrough,
                     p.fireColorMix,
                     p.fireColor,
                     1.0F
                  );
               }
            } catch (Throwable t) {
               disabled = true;
               t.printStackTrace();
            }
         }
      }
   }

   public static void invalidate() {
      releaseCaptureTextures();
      kawase.close();
      glass.close();
      outline.close();
      burn.close();
      capturing = false;
      disabled = false;
   }

   public static void releaseCaptureTextures() {
      closeTex(beforeColorView, beforeColor);
      beforeColorView = null;
      beforeColor = null;
      lastH = 0;
      lastW = 0;
   }

   public static void ensure(int w, int h) {
      if (w != lastW || h != lastH || beforeColor == null || beforeColor.isClosed()) {
         releaseCaptureTextures();
         kawase.close();
         outline.close();
         burn.close();
         GpuDevice dev = RenderSystem.getDevice();
         int colorUsage = 13;
         beforeColor = tex("before_color", colorUsage, GpuFormat.RGBA8_UNORM, w, h);
         beforeColorView = dev.createTextureView(beforeColor);
         lastW = w;
         lastH = h;
      }
   }

   public static GpuTexture tex(String name, int usage, GpuFormat fmt, int w, int h) {
      return RenderSystem.getDevice().createTexture(() -> "Templar bagaruki " + name, usage, fmt, w, h, 1, 1);
   }

   public static void closeTex(GpuTextureView v, GpuTexture t) {
      if (v != null) {
         v.close();
      }

      if (t != null) {
         t.close();
      }
   }

   public static GpuBuffer dummy() {
      if (dummy != null && !dummy.isClosed()) {
         return dummy;
      }

      ByteBuffer data = MemoryUtil.memAlloc(4);
      data.putInt(0).flip();

      try {
         dummy = RenderSystem.getDevice().createBuffer(() -> "Templar bagaruki dummy", 32, data);
      } finally {
         MemoryUtil.memFree(data);
      }

      return dummy;
   }
}
