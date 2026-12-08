package tech.templar.render;
import tech.templar.network.NetworkStateTracker;
import tech.templar.util.render.Capturer;
import tech.templar.util.render.Passe;
import tech.templar.util.player.SwapManager;

import net.minecraft.client.Minecraft;
import org.joml.Vector2f;

public interface BlurAware {
   Minecraft mc = Minecraft.getInstance();
   SwapManager swapManager = new SwapManager();
   NetworkStateTracker pc = new NetworkStateTracker();

   static BlurProvider blurProvider() {
      if (BlurProviders.blur == null) {
         BlurProviders.blur = new BlurProvider(BlurConfig.DEFAULT);
      }

      return BlurProviders.blur;
   }

   static BlurProvider hudBlurProvider() {
      if (BlurProviders.hudBlur == null) {
         BlurProviders.hudBlur = new BlurProvider(BlurConfig.DEFAULT, true);
      }

      return BlurProviders.hudBlur;
   }

   static void beginBlurFrame() {
      if (BlurProviders.blur != null) {
         BlurProviders.blur.beginFrame();
      }

      if (BlurProviders.hudBlur != null) {
         BlurProviders.hudBlur.beginFrame();
      }

      if (BlurProviders.liquidGlassBlur != null) {
         BlurProviders.liquidGlassBlur.beginFrame();
      }

      boolean paused = mc.isPaused();
      if (BlurProviders.blur != null) {
         BlurProviders.blur.setHoldStatic(paused);
      }

      if (BlurProviders.hudBlur != null) {
         BlurProviders.hudBlur.setHoldStatic(paused);
      }

      if (BlurProviders.liquidGlassBlur != null) {
         BlurProviders.liquidGlassBlur.setHoldStatic(paused);
      }
   }

   static BlurProvider liquidGlassBlurProvider() {
      if (BlurProviders.liquidGlassBlur == null) {
         BlurProviders.liquidGlassBlur = new BlurProvider(
            new BlurConfig(new Passe[]{new Passe(new Vector2f(1.0F, 0.0F), 2), new Passe(new Vector2f(0.0F, 1.0F), 2)})
         );
      }

      return BlurProviders.liquidGlassBlur;
   }

   static Capturer framebufferCapturer() {
      if (BlurProviders.capturer == null) {
         BlurProviders.capturer = new Capturer();
      }

      return BlurProviders.capturer;
   }
}
