package tech.templar.ui;
import tech.templar.util.text.ClientText;
import tech.templar.render.core.Color;
import tech.templar.render.BlurAware;
import tech.templar.render.BrandLogo;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.RectColors;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.Background;
import tech.templar.util.world.PreviousStyle;
import tech.templar.util.render.Rects;
import tech.templar.util.text.Texts;

import com.ferra13671.cometrenderer.CometRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.util.Util;
import org.joml.Vector4f;
import tech.templar.base.mixins.ILoadingOverlay;

public final class LoadingScreenRenderer implements BlurAware {
   public static final Color TEXT_BRIGHT = Color.of(228, 233, 245, 255);
   public static final Color MUTED = Color.of(107, 116, 148, 255);
   public static final Vector4f SHADER_COLOR = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
   public static final Runnable APPLY_SHADER_COLOR = () -> CometRenderer.getShaderColor().setColor(SHADER_COLOR);
   public static final long BACKGROUND_CLOCK_START = System.nanoTime();
   public static final java.nio.file.Path BACKGROUND_SELECTION = java.nio.file.Path.of("Templar", "menu-background.txt");
   public static PreviousStyle backgroundStyle = PreviousStyle.loadSelection(BACKGROUND_SELECTION);
   public static final String[] CLIENT_START_TEXTS = new String[]{"Загружаем клиент", "Проверяем модули", "Запускаем интерфейс", "Почти внутри"};
   public static final String[] RESOURCE_RELOAD_TEXTS = new String[]{"Загрузка", "Подготовка", "Инициализация", "Почти готово"};
   public static final long TEXT_DISPLAY_DURATION = 2200L;
   public static final long TEXT_TRANSITION_DURATION = 400L;
   public static LoadingOverlay trackedOverlay;
   public static int textIndex;
   public static long lastTextChange;
   public static boolean transitioning;
   public static long transitionStart;

   public static Color FIELD() {
      return AccentUtil.bgDeep(255.0);
   }

   public static Color ACCENT() {
      return AccentUtil.accent(255.0);
   }

   public static Color ACCENT_SOFT() {
      return AccentUtil.accentSoft(255.0);
   }

   public static float backgroundTime() {
      return (float)(System.nanoTime() - BACKGROUND_CLOCK_START) / 1.0E9F;
   }

   public static Background backgroundBatch(float width, float height, Runnable beforeDraw) {
      Background batch = beforeDraw == null ? new Background() : new Background(beforeDraw);
      return batch.fullscreen(width, height, backgroundTime())
         .colors(AccentUtil.bgDeep(255.0), AccentUtil.accentSurface(255.0))
         .themeColors(AccentUtil.bg(255.0), AccentUtil.accent(255.0))
         .shade(0.43137255F)
         .styles(backgroundStyle, backgroundStyle, 1.0F);
   }

   public static void render(LoadingOverlay overlay) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.gui.overlay() == overlay) {
         ILoadingOverlay state = (ILoadingOverlay)overlay;
         float width = mc.getWindow().getScreenWidth();
         float height = mc.getWindow().getScreenHeight();
         long now = Util.getMillis();
         if (trackedOverlay != overlay) {
            trackedOverlay = overlay;
            textIndex = 0;
            lastTextChange = now;
            transitioning = false;
         }

         long fadeOutStart = state.crm$$$getFadeOutStart();
         long fadeInStart = state.crm$$$getFadeInStart();
         float fadeOut = fadeOutStart > -1L ? (float)(now - fadeOutStart) / 1000.0F : -1.0F;
         float fadeInTime = fadeInStart > -1L ? (float)(now - fadeInStart) / 500.0F : -1.0F;
         float bgAlpha;
         if (fadeOut >= 1.0F) {
            bgAlpha = 1.0F - clamp01(fadeOut - 1.0F);
         } else if (state.crm$$$getFadeIn()) {
            bgAlpha = Math.max(clamp01(fadeInTime), 0.15F);
         } else {
            bgAlpha = 1.0F;
         }

         float contentAlpha = fadeOut > -1.0F ? (1.0F - clamp01(fadeOut)) * bgAlpha : bgAlpha;
         if (!(bgAlpha <= 0.005F)) {
            SHADER_COLOR.set(1.0F, 1.0F, 1.0F, bgAlpha);

            try (Background background = backgroundBatch(width, height, APPLY_SHADER_COLOR)) {
               background.build().tryDraw();
            }

            if (!(contentAlpha <= 0.005F)) {
               float centerX = width / 2.0F;
               float centerY = height / 2.0F;
               float breathe = (float)Math.sin(now / 1300.0) * 4.0F;
               Font brandFont = FontRegistry.sfbold(24);
               Font statusFont = FontRegistry.sfbold(13);
               float progress = state.crm$$$getCurrentProgress();

               float logoHeight = 46.0F;
               float logoWidth = BrandLogo.width(logoHeight);
               BrandLogo.draw(centerX - logoWidth / 2.0F, centerY - 92.0F + breathe, logoHeight, withAlpha(ACCENT(), contentAlpha));
               try (Texts texts = new Texts(brandFont)
                     .text(new PickerTitle("Templar", centerX, centerY + 2.0F).withFont(brandFont).withColor(withAlpha(TEXT_BRIGHT, contentAlpha)).centered())) {
                  appendStatusText(texts, statusFont, centerX, centerY + 34.0F, now, state.crm$$$getFadeIn(), contentAlpha);
                  texts.build().tryDraw().close();
                  float barWidth = 420.0F;
                  float barHeight = 8.0F;
                  float barX = centerX - barWidth / 2.0F;
                  float barY = height * 0.76F;
                  float fill = Math.max(barHeight, barWidth * progress);

                  try (Rects bar = new Rects().rectSizedColor(barX, barY, barWidth, barHeight, barHeight / 2.0F, withAlpha(FIELD(), contentAlpha))) {
                     if (progress > 0.005F) {
                        bar.rectSized(
                           barX,
                           barY,
                           fill,
                           barHeight,
                           barHeight / 2.0F,
                           RectColors.horizontalGradient(withAlpha(ACCENT(), contentAlpha), withAlpha(ACCENT_SOFT(), contentAlpha))
                        );
                     }

                     bar.build().tryDraw().close();
                     String percent = (int)(progress * 100.0F) + "%";
                     new Texts(statusFont)
                        .text(new PickerTitle(percent, centerX, barY + 20.0F).withFont(statusFont).withColor(withAlpha(MUTED, contentAlpha)).centered())
                        .build()
                        .tryDraw()
                        .close();
                  }
               }
            }
         }
      }
   }

   public static void appendStatusText(Texts texts, Font font, float centerX, float baseY, long now, boolean clientStart, float alpha) {
      String[] phrases = clientStart ? CLIENT_START_TEXTS : RESOURCE_RELOAD_TEXTS;
      if (!transitioning && textIndex < phrases.length - 1 && now - lastTextChange >= 2200L) {
         transitioning = true;
         transitionStart = now;
      }

      float currentOffset = 0.0F;
      float currentAlpha = 1.0F;
      float nextOffset = 0.0F;
      float nextAlpha = 0.0F;
      if (transitioning) {
         float raw = clamp01((float)(now - transitionStart) / 400.0F);
         float eased = 1.0F - (1.0F - raw) * (1.0F - raw);
         currentOffset = 12.0F * eased;
         currentAlpha = clamp01(1.0F - eased * 1.5F);
         nextOffset = -10.0F * (1.0F - eased);
         nextAlpha = clamp01(eased * 1.3F);
         if (raw >= 1.0F) {
            transitioning = false;
            textIndex = Math.min(textIndex + 1, phrases.length - 1);
            lastTextChange = now;
            currentOffset = 0.0F;
            currentAlpha = 1.0F;
         }
      }

      if (currentAlpha > 0.01F) {
         texts.text(
            new PickerTitle(ClientText.label(phrases[textIndex]), centerX, baseY + currentOffset).withFont(font).withColor(withAlpha(MUTED, alpha * currentAlpha)).centered()
         );
      }

      if (transitioning && nextAlpha > 0.01F && textIndex + 1 < phrases.length) {
         texts.text(
            new PickerTitle(ClientText.label(phrases[textIndex + 1]), centerX, baseY + nextOffset).withFont(font).withColor(withAlpha(MUTED, alpha * nextAlpha)).centered()
         );
      }
   }

   public static Color withAlpha(Color color, float alpha) {
      float[] c = color.getColor();
      return Color.of(c[0], c[1], c[2], c[3] * clamp01(alpha));
   }

   public static float clamp01(float value) {
      return Math.clamp(value, 0.0F, 1.0F);
   }
}
