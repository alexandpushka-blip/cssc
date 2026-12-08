package tech.templar.util.render;

import tech.templar.util.math.Easing;

/** Shared time-based easing helpers for UI motion. Durations are milliseconds. */
public final class UiAnimation {
   public static final long HOVER_MS = 150L;
   public static final long MOTION_MS = 200L;
   public static final long REVEAL_MS = 220L;

   private UiAnimation() { }

   public static Animation create(long durationMillis) {
      return new Animation(Math.clamp(durationMillis, 100L, 250L), Easing.EASE_OUT_CUBIC);
   }

   public static float animate(Animation animation, double target) {
      animation.update();
      animation.animate(target);
      return (float)animation.getValue();
   }

   public static float animate(Animation animation, boolean target) {
      return animate(animation, target ? 1.0 : 0.0);
   }

   public static float easeOutCubic(float progress) {
      float t = Math.clamp(progress, 0.0F, 1.0F);
      float inverse = 1.0F - t;
      return 1.0F - inverse * inverse * inverse;
   }

   /** Frame-rate independent exponential smoothing, expressed as a duration. */
   public static float approach(float current, float target, float deltaSeconds, float durationMillis) {
      if (durationMillis <= 0.0F) return target;
      if (deltaSeconds <= 0.0F) return current;
      // Sampling a cubic decay in continuous time keeps the same response at every FPS.
      float retention = (float)Math.exp(-deltaSeconds * 1000.0F / durationMillis);
      return current + (target - current) * easeOutCubic(1.0F - retention);
   }

   public static float progress(long startNanos, long nowNanos, long durationMillis) {
      if (durationMillis <= 0L) return 1.0F;
      return easeOutCubic((nowNanos - startNanos) / (durationMillis * 1_000_000.0F));
   }
}
