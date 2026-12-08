package tech.templar.world;

import java.util.Random;

/** Time-based speed variation and a gradual transition from acquisition to tracking. */
public final class BuilderRotationDynamics {
   public record RandomSpeed(boolean enabled, float minimum, float maximum,
                             float minimumInterval, float maximumInterval,
                             float smoothness, boolean independentAxes) {
   }

    public record Tracking(boolean enabled, float yawSpeed, float pitchSpeed,
                           float angle, float smoothness, float exitMultiplier, boolean rayOnly) {
    }

    public record Cruise(boolean enabled, float farPercent, float nearPercent,
                         float angle, float smoothness, String curve) {
   }

   public record Speeds(float yaw, float pitch, float trackingBlend) {
   }

   private final Random random = new Random();
   private long lastUpdateNanos;
   private Object trackingTarget;
   private boolean tracking;
   private boolean wasRandomizing;
   private boolean independentAxes;
    private float trackingBlend;
    private float cruiseFactor = 1.0F;
   private float yawFactor = 1.0F;
   private float pitchFactor = 1.0F;
   private float targetYawFactor = 1.0F;
   private float targetPitchFactor = 1.0F;
   private double untilNextSample;

    public Speeds update(Object target, boolean rayOnTarget, float angularError,
                         float baseYaw, float basePitch, RandomSpeed variation, Tracking follow, Cruise cruise) {
      long now = System.nanoTime();
      float seconds = this.lastUpdateNanos == 0L ? 0.0F
         : (float)Math.clamp((now - this.lastUpdateNanos) / 1_000_000_000.0, 0.0, 0.1);
      this.lastUpdateNanos = now;

      if (this.trackingTarget != target) {
         this.trackingTarget = target;
         this.tracking = false;
      }
       float trackingAngle = bounded(follow.angle(), 0.1F, 90.0F, 3.0F);
      if (!follow.enabled()) {
         this.tracking = false;
       } else if (rayOnTarget || !follow.rayOnly() && angularError <= trackingAngle) {
          this.tracking = true;
       } else if (follow.rayOnly() || angularError > trackingAngle * bounded(follow.exitMultiplier(), 1.05F, 4.0F, 1.5F) + 0.5F) {
          // A wider exit angle keeps speeds from toggling at the entry boundary.
          this.tracking = false;
      }
      this.trackingBlend += ((this.tracking ? 1.0F : 0.0F) - this.trackingBlend)
         * response(seconds, follow.smoothness());

      this.untilNextSample -= seconds;
      if (variation.enabled()) {
          float first = bounded(variation.minimum(), 0.1F, 3.0F, 0.8F);
          float second = bounded(variation.maximum(), 0.1F, 3.0F, 1.1F);
         float minimum = Math.min(first, second);
         float maximum = Math.max(first, second);
         if (!this.wasRandomizing || this.independentAxes != variation.independentAxes() || this.untilNextSample <= 0.0) {
            this.targetYawFactor = this.sample(minimum, maximum);
            this.targetPitchFactor = variation.independentAxes() ? this.sample(minimum, maximum) : this.targetYawFactor;
             float intervalA = bounded(variation.minimumInterval(), 0.05F, 5.0F, 0.3F);
             float intervalB = bounded(variation.maximumInterval(), 0.05F, 5.0F, 0.8F);
            this.untilNextSample = this.sample(Math.min(intervalA, intervalB), Math.max(intervalA, intervalB));
         }
         this.targetYawFactor = Math.clamp(this.targetYawFactor, minimum, maximum);
         this.targetPitchFactor = Math.clamp(this.targetPitchFactor, minimum, maximum);
      } else {
         // Turning random speed off also returns to the base speed gradually.
         this.targetYawFactor = 1.0F;
         this.targetPitchFactor = 1.0F;
      }
      this.wasRandomizing = variation.enabled();
      this.independentAxes = variation.independentAxes();
       float response = response(seconds, variation.smoothness());
       this.yawFactor += (this.targetYawFactor - this.yawFactor) * response;
       this.pitchFactor += (this.targetPitchFactor - this.pitchFactor) * response;

       float targetCruise = cruise.enabled() ? cruiseFactor(angularError, cruise) : 1.0F;
       this.cruiseFactor += (targetCruise - this.cruiseFactor) * response(seconds, cruise.smoothness());

       float yaw = bounded(baseYaw, 1.0F, 180.0F, 48.0F);
       float pitch = bounded(basePitch, 1.0F, 180.0F, 36.0F);
       yaw += (bounded(follow.yawSpeed(), 1.0F, 180.0F, 18.0F) - yaw) * this.trackingBlend;
       pitch += (bounded(follow.pitchSpeed(), 1.0F, 180.0F, 12.0F) - pitch) * this.trackingBlend;
       return new Speeds(Math.clamp(yaw * this.yawFactor * this.cruiseFactor, 0.2F, 540.0F),
          Math.clamp(pitch * this.pitchFactor * this.cruiseFactor, 0.2F, 540.0F), this.trackingBlend);
   }

   public void reset() {
      this.lastUpdateNanos = 0L;
      this.trackingTarget = null;
      this.tracking = false;
      this.wasRandomizing = false;
      this.independentAxes = false;
       this.trackingBlend = 0.0F;
       this.cruiseFactor = 1.0F;
      this.yawFactor = this.pitchFactor = 1.0F;
      this.targetYawFactor = this.targetPitchFactor = 1.0F;
      this.untilNextSample = 0.0;
   }

    private float sample(float minimum, float maximum) {
      // Equal bounds are a valid fixed value, including for the interval sliders.
      return minimum + (maximum - minimum) * this.random.nextFloat();
    }

    private static float cruiseFactor(float error, Cruise cruise) {
      float angle = bounded(cruise.angle(), 1.0F, 180.0F, 45.0F);
       float progress = Math.clamp(error / angle, 0.0F, 1.0F);
       float curved = switch (cruise.curve() == null ? "Плавно" : cruise.curve()) {
          case "Линейно" -> progress;
          case "Резко" -> progress * progress;
          default -> progress * progress * (3.0F - 2.0F * progress);
       };
       float far = bounded(cruise.farPercent(), 10.0F, 200.0F, 100.0F);
      float near = bounded(cruise.nearPercent(), 10.0F, 200.0F, 35.0F);
       return (near + (far - near) * curved) / 100.0F;
    }

   private static float response(float seconds, float smoothness) {
      return (float)-Math.expm1(-seconds / bounded(smoothness, 0.02F, 2.0F, 0.25F));
   }

   private static float bounded(float value, float minimum, float maximum, float fallback) {
      return Float.isFinite(value) ? Math.clamp(value, minimum, maximum) : fallback;
   }
}
