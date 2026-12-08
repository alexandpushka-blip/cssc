package tech.templar.util.render;
import tech.templar.util.ui.Controller;
import tech.templar.render.core.Color;
import tech.templar.config.SettingsStyleStore;
import tech.templar.render.BlurBatch;
import tech.templar.render.BlurConfig;
import tech.templar.render.BlurProvider;
import tech.templar.render.RenderBootstrap;
import tech.templar.ui.PauseMenuCapture;

import com.ferra13671.cometrenderer.CometRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import org.joml.Vector2f;
import org.slf4j.LoggerFactory;
import tech.templar.Templar;

public final class HidesHudUtil {
   public static BlurProvider scene;
   public static int blurAmount = -1;
   public static float blurScale = -1.0F;

   public static boolean hidesHud() {
      Controller controller = SettingsStyleStore.current();
      return controller != null && !(controller.screen() instanceof PauseScreen);
   }

   public static void prepareBackground() {
      Minecraft mc = Minecraft.getInstance();
      if (SettingsStyleStore.current() != null && mc.level != null && mc.gui.overlay() == null) {
         int amount = mc.options.getMenuBackgroundBlurriness();
         float scale = (float)mc.getWindow().getScreenWidth() / Math.max(1, mc.getWindow().getGuiScaledWidth());
         if (scene == null || amount != blurAmount || scale != blurScale) {
            float offset = amount <= 0 ? 0.0F : 1.25F * scale;
            int radius = Math.max(1, amount + 1);
            BlurConfig config = new BlurConfig(new Passe[]{new Passe(new Vector2f(offset, 0.0F), radius), new Passe(new Vector2f(0.0F, offset), radius)});
            if (scene == null) {
               scene = new BlurProvider(config);
            } else {
               scene.setBlurConfig(config);
            }

            blurAmount = amount;
            blurScale = scale;
         }

         scene.beginFrame();
         scene.ensurePrepared();
      }
   }

   public static void beforeGui() {
      Controller controller = SettingsStyleStore.current();
      if (controller != null && !controller.customLayout()) {
         draw(controller, false);
      }
   }

   public static void afterGui() {
      Controller controller = SettingsStyleStore.current();
      if (controller != null) {
         draw(controller, true);
      } else {
         PauseMenuCapture.clear();
      }
   }

   public static void draw(Controller controller, boolean contents) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.gui.overlay() != null) {
         PauseMenuCapture.clear();
      } else {

         CometRenderer.setDefaultBlend();
         RenderBootstrap.getMainFramebuffer().bind(true);
         RenderBootstrap.clearSamplers();
         Templar.getInstance().getCrmInstance().setupUIMatrix();
         float previousAlpha = Color.getGlobalAlpha();
         Color.globalAlpha(1.0F);

         try {
            if (!contents || controller.customLayout()) {
               background();
            }

            if (!contents) {
               PauseMenuCapture.render(controller.screen());
            }

            if (contents) {
               controller.render((float)mc.mouseHandler.xpos(), (float)mc.mouseHandler.ypos());
               PauseMenuCapture.clear();
            }
         } catch (RuntimeException exception) {
            LoggerFactory.getLogger("TemplarSettings").error("Modern settings rendering failed", exception);
         } finally {
            Color.globalAlpha(previousAlpha);
            Templar.getInstance().getCrmInstance().restoreUIMatrix();
         }
      }
   }

   public static void background() {
      Minecraft mc = Minecraft.getInstance();
      float width = mc.getWindow().getScreenWidth();
      float height = mc.getWindow().getScreenHeight();
      if (mc.level != null && scene != null) {
         try (BlurBatch blur = new BlurBatch(scene)) {
            blur.rectSized(0.0F, 0.0F, width, height, 0.0F).build().tryDraw();
         }
      }

      try (Rects rect = new Rects()) {
         rect.rectSizedColor(0.0F, 0.0F, width, height, 0.0F, Color.ofRGBA(mc.level == null ? -16053488 : -1693840877)).build().tryDraw();
      }
   }
}
