package tech.templar.util.render;

import tech.templar.render.core.Color;
import tech.templar.ui.ThemeManager;

/**
 * UI palette tokens. Renderers choose roles here instead of embedding RGB values.
 * Black and Blur share opaque neutral surfaces so world colors cannot reduce text contrast.
 */
public final class AccentUtil {
   public static final int ACCENT = 0xFF72C8EA;
   public static final int ACCENT_DIM = 0xFF4FA8CC;
   public static final int BG = 0xFF15171C;
   public static final int BG_DEEP = 0xFF0E1014;
   public static final int SURFACE = 0xFF1C1F26;
   public static final int SURFACE_2 = 0xFF232833;
   public static final int SURFACE_HOVER = 0xFF28303C;
   public static final int SURFACE_LINE = 0xFF313947;
   public static final int TEXT_PRIMARY = 0xFFF2F5F8;
   public static final int TEXT_SECONDARY = 0xFFC2C9D2;
   public static final int TEXT_MUTED = 0xFF8C949F;
   public static final int DROPDOWN = 0xFF252A32;
   public static final int DROPDOWN_LIGHT = 0xFFE4E8EF;
   public static final int LIGHT_BG = 0xFFFFFFFF;
   public static final int LIGHT_BG_DEEP = 0xFFF8F9FC;
   public static final int LIGHT_SURFACE = 0xFFF1F3F7;
   public static final int LIGHT_SURFACE_2 = 0xFFE9EDF3;
   public static final int LIGHT_HOVER = 0xFFE1E6EE;
   public static final int LIGHT_LINE = 0xFFCBD2DD;
   public static final int LIGHT_TEXT = 0xFF101318;
   public static final int LIGHT_SECONDARY = 0xFF303745;
   public static final int LIGHT_MUTED = 0xFF515C6B;
   public static final int WHITE = 0xFFFFFFFF;
   public static final int BLACK = 0xFF000000;
   private static final int DROPDOWN_HOVER = 0xFF303743;
   private static final int LIGHT_DROPDOWN_HOVER = 0xFFD7DEE8;
   public static final int SCROLL_TRACK = 0xFF111318;
   private static int cachedPrimary;
   private static int cachedSecondary;
   private static boolean cachedLight;
   private static int cachedAccentText;
   private static int cachedAccentDim;
   private static int cachedTextOnAccent;

   public static Color accent(double alpha) {
      return of(ThemeManager.primary(), alpha);
   }

   public static Color accentSecondary(double alpha) {
      return of(ThemeManager.secondary(), alpha);
   }

   public static Color accentSoft(double alpha) {
      return of(lift(ThemeManager.primary(), 0.18F), alpha);
   }

   public static Color accentDim(double alpha) {
      updateAccentColors();
      return of(cachedAccentDim, alpha);
   }

   public static Color accentIcon(double alpha) {
      // Icons are decorative accents, not text: preserve the selected theme hue exactly.
      return of(ThemeManager.primary(), alpha);
   }

   public static Color accentText(double alpha) {
      updateAccentColors();
      return of(cachedAccentText, alpha);
   }

   public static Color accentSurface(double alpha) {
      return of(selectionRgb(), alpha);
   }

   private static int selectionRgb() {
      return mix(isLight() ? LIGHT_SURFACE : BG, ThemeManager.primary(), isLight() ? 0.12F : 0.16F);
   }

   public static Color bg(double alpha) {
      return of(isLight() ? LIGHT_BG : BG, alpha);
   }

   public static Color bgDeep(double alpha) {
      return of(isLight() ? LIGHT_BG_DEEP : BG_DEEP, alpha);
   }

   public static Color surface(double alpha) {
      return of(isLight() ? LIGHT_SURFACE : SURFACE, alpha);
   }

   public static Color surface2(double alpha) {
      return of(isLight() ? LIGHT_SURFACE_2 : SURFACE_2, alpha);
   }

   public static Color surfaceHover(double alpha) {
      return of(isLight() ? LIGHT_HOVER : SURFACE_HOVER, alpha);
   }

   public static Color surfaceLine(double alpha) {
      return of(isLight() ? LIGHT_LINE : SURFACE_LINE, alpha);
   }

   /** A quiet inset layer for open Mode and MultiBoolean menus. */
   public static Color dropdown(double alpha) {
      return of(isLight() ? DROPDOWN_LIGHT : DROPDOWN, alpha);
   }

   public static Color dropdownHover(double alpha) {
      return of(isLight() ? LIGHT_DROPDOWN_HOVER : DROPDOWN_HOVER, alpha);
   }

   public static Color scrollTrack(double alpha) {
      return of(isLight() ? 0xFFDCE1E8 : SCROLL_TRACK, alpha);
   }

   public static Color scrollThumb(double alpha) {
      return of(isLight() ? 0xFF798494 : 0xFF66707D, alpha);
   }

   public static Color backdrop(double alpha) {
      return of(isLight() ? 0xFF151A22 : 0xFF040509, alpha);
   }

   public static Color lightBackground(double alpha) {
      return of(LIGHT_BG, alpha);
   }

   public static Color darkBackground(double alpha) {
      return of(BG_DEEP, alpha);
   }

   /** Neutral texture tint; never theme-tint player skins or item images. */
   public static Color textureTint(double alpha) {
      return of(WHITE, alpha);
   }

   public static float lightness() {
      return isLight() ? 1.0F : 0.08F;
   }

   public static boolean isLight() {
      return ThemeManager.isLightBackground();
   }

   public static Color textPrimary(double alpha) {
      return of(isLight() ? LIGHT_TEXT : TEXT_PRIMARY, alpha);
   }

   public static Color textSecondary(double alpha) {
      return of(isLight() ? LIGHT_SECONDARY : TEXT_SECONDARY, alpha);
   }

   public static Color textColor(int rgb, double alpha) {
      int r = rgb >> 16 & 0xFF;
      int g = rgb >> 8 & 0xFF;
      int b = rgb & 0xFF;
      int min = Math.min(r, Math.min(g, b));
      int max = Math.max(r, Math.max(g, b));
      return isLight() && min >= 190 && max - min <= 24 ? textPrimary(alpha) : of(rgb, alpha);
   }

   public static Color textMuted(double alpha) {
      return of(isLight() ? LIGHT_MUTED : TEXT_MUTED, alpha);
   }

   public static Color textOnAccent(double alpha) {
      updateAccentColors();
      return of(cachedTextOnAccent, alpha);
   }

   public static Color textOn(Color background, double alpha) {
      float[] channels = background.getColor();
      int rgb = Math.round(channels[0] * 255.0F) << 16
         | Math.round(channels[1] * 255.0F) << 8
         | Math.round(channels[2] * 255.0F);
      int dark = 0xFF000000;
      return of(contrast(dark, rgb) >= contrast(0xFFFFFFFF, rgb) ? dark : 0xFFFFFFFF, alpha);
   }

   public static Color highlight(double alpha) {
      return of(isLight() ? 0xFF101318 : 0xFFFFFFFF, alpha);
   }

   public static int highlightRgb() {
      return isLight() ? 0xFF101318 : 0xFFFFFFFF;
   }

   public static float textBlend() {
      return isLight() ? 1.0F : 0.0F;
   }

   private static void updateAccentColors() {
      int primary = ThemeManager.primary();
      int secondary = ThemeManager.secondary();
      boolean light = isLight();
      if (cachedPrimary == primary && cachedSecondary == secondary && cachedLight == light) {
         return;
      }

      cachedPrimary = primary;
      cachedSecondary = secondary;
      cachedLight = light;
      cachedAccentText = readableAccent(primary, light);
      int dim = mix(primary, secondary, 0.65F);
      cachedAccentDim = readableAccent(dim, light);
      int dark = 0xFF101318;
      cachedTextOnAccent = contrast(dark, primary) >= contrast(0xFFFFFFFF, primary) ? dark : 0xFFFFFFFF;
   }

   private static int readableAccent(int color, boolean light) {
      int background = light ? LIGHT_DROPDOWN_HOVER : DROPDOWN_HOVER;
      int target = light ? LIGHT_TEXT : WHITE;
      for (int i = 0; i <= 20; i++) {
         int candidate = mix(color, target, i / 20.0F);
         if (contrast(candidate, background) >= 5.0F && contrast(candidate, selectionRgb()) >= 5.0F) {
            return candidate;
         }
      }

      return target;
   }

   private static float contrast(int first, int second) {
      float a = relativeLuminance(first);
      float b = relativeLuminance(second);
      return (Math.max(a, b) + 0.05F) / (Math.min(a, b) + 0.05F);
   }

   private static float relativeLuminance(int rgb) {
      return 0.2126F * linearChannel(rgb >> 16 & 0xFF)
         + 0.7152F * linearChannel(rgb >> 8 & 0xFF)
         + 0.0722F * linearChannel(rgb & 0xFF);
   }

   private static float linearChannel(int channel) {
      float value = channel / 255.0F;
      return value <= 0.04045F ? value / 12.92F : (float)Math.pow((value + 0.055F) / 1.055F, 2.4);
   }

   public static float smoothstep(float edge0, float edge1, float x) {
      float t = Math.clamp((x - edge0) / (edge1 - edge0), 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   public static float luminance(int rgb) {
      float r = (rgb >> 16 & 0xFF) / 255.0F;
      float g = (rgb >> 8 & 0xFF) / 255.0F;
      float b = (rgb & 0xFF) / 255.0F;
      return 0.2126F * r + 0.7152F * g + 0.0722F * b;
   }

   public static Color of(int rgb, double alpha) {
      return Color.of(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, alpha);
   }

   public static int mix(int from, int to, float amount) {
      int r = (int)((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * amount);
      int g = (int)((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * amount);
      int b = (int)((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * amount);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   public static int lift(int color, float amount) {
      return mix(color, -1, amount);
   }
}
