package tech.templar.render.ambience.autumn;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

/** World-anchored Perlin colors; no random state is touched by asynchronous chunk builders. */
public final class AutumnPalette {
   public enum Style { MIXED, GOLDEN, CRIMSON }
   private static final ImprovedNoise PATCH = new ImprovedNoise(RandomSource.create(0x632BE59BD9B4E019L));
   private static final ImprovedNoise MICRO = new ImprovedNoise(RandomSource.create(0x9E3779B97F4A7C15L));

   private AutumnPalette() { }

   public static int foliage(int x, int y, int z, Style style) {
      double n = Math.clamp(0.5 + PATCH.noise(x * 0.045, 0.0, z * 0.045) * 1.15
         + MICRO.noise(x * 0.7, y * 0.7, z * 0.7) * 0.09, 0.0, 1.0);
      if (style == Style.GOLDEN) n = 0.26 + n * 0.29;
      if (style == Style.CRIMSON) n = 0.70 + n * 0.30;
      return color(n);
   }

   public static int color(double n) {
      n = Math.clamp(n, 0.0, 1.0);
      if (n < 0.25) return 0xFF9E8A28;
      if (n < 0.55) return mix(0xFF9E8A28, 0xFFE8A317, (float)((n - 0.25) / 0.30));
      if (n < 0.80) return mix(0xFFE8A317, 0xFFD95B16, (float)((n - 0.55) / 0.25));
      return mix(0xFFD95B16, 0xFFB5261A, (float)((n - 0.80) / 0.20));
   }

   public static int birch(int x, int y, int z) {
      return foliage(x, y, z, Style.GOLDEN);
   }

   public static int grass(int original) {
      return mix(original | 0xFF000000, 0xFFA68932, 0.42F);
   }

   public static int brightness(int color, float scale) {
      int r = Math.clamp(Math.round((color >> 16 & 255) * scale), 0, 255);
      int g = Math.clamp(Math.round((color >> 8 & 255) * scale), 0, 255);
      int b = Math.clamp(Math.round((color & 255) * scale), 0, 255);
      return color & 0xFF000000 | r << 16 | g << 8 | b;
   }

   public static int mix(int from, int to, float amount) {
      amount = Math.clamp(amount, 0.0F, 1.0F);
      int r = Math.round((from >> 16 & 255) + ((to >> 16 & 255) - (from >> 16 & 255)) * amount);
      int g = Math.round((from >> 8 & 255) + ((to >> 8 & 255) - (from >> 8 & 255)) * amount);
      int b = Math.round((from & 255) + ((to & 255) - (from & 255)) * amount);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }
}
