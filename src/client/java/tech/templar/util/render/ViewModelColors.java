package tech.templar.util.render;

import tech.templar.render.core.Color;
import tech.templar.ui.ThemeManager;

public final class ViewModelColors {
   public static final int TEXT_PRIMARY_DARK = -1775115;
   public static final int TEXT_SECONDARY_DARK = -6248256;
   public static final int TEXT_MUTED_DARK = -9735020;
   public static final int TEXT_PRIMARY_LIGHT = -15723750;
   public static final int TEXT_SECONDARY_LIGHT = -12827818;
   public static final int TEXT_MUTED_LIGHT = -9801338;

   public static Color accent(double alpha) {
      return of(ThemeManager.primary(), alpha);
   }

   public static Color accentSoft(double alpha) {
      return of(lift(ThemeManager.primary(), 0.18F), alpha);
   }

   public static Color accentDim(double alpha) {
      return of(mix(ThemeManager.secondary(), ThemeManager.primary(), 0.22F), alpha);
   }

   public static Color accentSurface(double alpha) {
      return of(mix(ThemeManager.secondary(), ThemeManager.primary(), 0.34F), alpha);
   }

   public static Color bg(double alpha) {
      return of(ThemeManager.secondary(), alpha);
   }

   public static Color bgDeep(double alpha) {
      return of(mix(ThemeManager.secondary(), -16777216, 0.38F), alpha);
   }

   public static Color surface(double alpha) {
      return of(mix(ThemeManager.secondary(), ThemeManager.primary(), 0.07F), alpha);
   }

   public static Color surface2(double alpha) {
      return of(lift(ThemeManager.secondary(), 0.05F), alpha);
   }

   public static Color surfaceHover(double alpha) {
      return of(mix(ThemeManager.secondary(), ThemeManager.primary(), 0.16F), alpha);
   }

   public static Color surfaceLine(double alpha) {
      return of(mix(ThemeManager.secondary(), ThemeManager.primary(), 0.11F), alpha);
   }

   public static float lightness() {
      return luminance(ThemeManager.secondary());
   }

   public static boolean isLight() {
      return lightness() > 0.55F;
   }

   public static Color textPrimary(double alpha) {
      return of(mix(-1775115, -15723750, textBlend()), alpha);
   }

   public static Color textSecondary(double alpha) {
      return of(mix(-6248256, -12827818, textBlend()), alpha);
   }

   public static Color textMuted(double alpha) {
      return of(mix(-9735020, -9801338, textBlend()), alpha);
   }

   public static Color textOnAccent(double alpha) {
      return of(luminance(ThemeManager.primary()) > 0.62F ? -15723750 : -1, alpha);
   }

   public static Color highlight(double alpha) {
      return of(isLight() ? -15723750 : -1, alpha);
   }

   public static float textBlend() {
      return smoothstep(0.42F, 0.72F, lightness());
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
