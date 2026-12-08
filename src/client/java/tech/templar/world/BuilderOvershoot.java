package tech.templar.world;

import java.util.Random;

/** One bounded excursion past an acquired aim point, followed by a smooth return. */
public final class BuilderOvershoot {
   public record Settings(boolean enabled, float chance, float yaw, float pitch,
                          float triggerAngle, float outwardMillis, float returnMillis,
                          float cooldownMillis, boolean oncePerTarget, int maxRepetitions,
                          String mistakeType) {
   }

   private final Random random = new Random();
   private Object target;
   private long lastUpdateNanos;
   private boolean armed;
   private int repetitions;
   private boolean active;
   private float yawDirection;
   private float pitchDirection;
   private float yawExcursion;
   private float pitchExcursion;
   private double elapsed;
   private double cooldown;
   private double outwardSeconds;
   private double returnSeconds;
   private float enableBlend;

   public Rotation update(Object target, float yawError, float pitchError, Settings settings) {
      long now = System.nanoTime();
      double seconds = this.lastUpdateNanos == 0L ? 0.0
         : Math.clamp((now - this.lastUpdateNanos) / 1_000_000_000.0, 0.0, 0.1);
      this.lastUpdateNanos = now;
      if (this.target != target) {
         this.target = target;
         this.armed = false;
          this.repetitions = 0;
         // Let an existing excursion finish instead of snapping its offset to zero.
      }
      float response = (float)-Math.expm1(-seconds / 0.12);
      this.enableBlend += ((settings.enabled() ? 1.0F : 0.0F) - this.enableBlend) * response;
       float error = (float)Math.hypot(yawError, pitchError);
       float trigger = bounded(settings.triggerAngle(), 0.5F, 12.0F, 2.5F);
       int maximumRepetitions = settings.oncePerTarget() ? 1 : Math.clamp(settings.maxRepetitions(), 1, 5);
       this.cooldown = Math.max(0.0, this.cooldown - seconds);
       if (!this.active && error > Math.max(6.0F, trigger * 2.0F)
          && this.repetitions < maximumRepetitions) {
         this.armed = true;
         this.yawDirection = Math.abs(yawError) < 0.05F ? 0.0F : Math.signum(yawError);
         this.pitchDirection = Math.abs(pitchError) < 0.05F ? 0.0F : Math.signum(pitchError);
       }
       if (settings.enabled() && this.armed && !this.active && this.cooldown <= 0.0 && error <= trigger) {
          this.armed = false;
          this.repetitions++;
          this.cooldown = bounded(settings.cooldownMillis(), 300.0F, 3000.0F, 900.0F) / 1000.0;
          if (this.random.nextFloat() * 100.0F < bounded(settings.chance(), 0.0F, 100.0F, 35.0F)) {
             float[] direction = this.mistakeDirection(settings.mistakeType());
             float strength = 0.7F + this.random.nextFloat() * 0.3F;
             this.yawExcursion = direction[0] * bounded(settings.yaw(), 0.0F, 5.0F, 1.0F) * strength;
             this.pitchExcursion = direction[1] * bounded(settings.pitch(), 0.0F, 5.0F, 0.5F) * strength;
            this.outwardSeconds = bounded(settings.outwardMillis(), 50.0F, 500.0F, 120.0F) / 1000.0;
            this.returnSeconds = bounded(settings.returnMillis(), 100.0F, 1500.0F, 350.0F) / 1000.0;
            this.elapsed = 0.0;
            this.active = true;
         }
      }
      if (!this.active) return new Rotation(0.0F, 0.0F);
      this.elapsed += seconds;
      double envelope;
      if (this.elapsed < this.outwardSeconds) {
         envelope = smooth(this.elapsed / this.outwardSeconds);
      } else {
         envelope = 1.0 - smooth(Math.clamp((this.elapsed - this.outwardSeconds) / this.returnSeconds, 0.0, 1.0));
      }
      if (this.elapsed >= this.outwardSeconds + this.returnSeconds) {
         this.active = false;
         envelope = 0.0;
      }
      return new Rotation((float)(this.yawExcursion * envelope * this.enableBlend),
         (float)(this.pitchExcursion * envelope * this.enableBlend));
   }

   private float[] mistakeDirection(String mistakeType) {
      String selected = mistakeType == null ? "Перелёт" : mistakeType;
      if ("Случайный".equals(selected)) {
         selected = switch (this.random.nextInt(3)) {
            case 0 -> "Перелёт";
            case 1 -> "Недолёт";
            default -> "Сбоку";
         };
      }

      float directionYaw = this.yawDirection;
      float directionPitch = this.pitchDirection;
      if ("Недолёт".equals(selected)) {
         directionYaw = -directionYaw;
         directionPitch = -directionPitch;
      } else if ("Сбоку".equals(selected)) {
         float previousYaw = directionYaw;
         directionYaw = -directionPitch;
         directionPitch = previousYaw;
         if (this.random.nextBoolean()) {
            directionYaw = -directionYaw;
            directionPitch = -directionPitch;
         }
      }

      return new float[]{directionYaw, directionPitch};
   }

   public void reset() {
      this.target = null;
      this.lastUpdateNanos = 0L;
       this.armed = this.active = false;
       this.repetitions = 0;
      this.yawDirection = this.pitchDirection = 0.0F;
      this.yawExcursion = this.pitchExcursion = this.enableBlend = 0.0F;
      this.elapsed = this.cooldown = 0.0;
   }

   private static double smooth(double value) {
      return value * value * value * (value * (value * 6.0 - 15.0) + 10.0);
   }

   private static float bounded(float value, float minimum, float maximum, float fallback) {
      return Float.isFinite(value) ? Math.clamp(value, minimum, maximum) : fallback;
   }
}
