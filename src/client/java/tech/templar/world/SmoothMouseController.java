package tech.templar.world;

import net.minecraft.util.Mth;

/** Mouse smoothing with independent speeds and acceleration, expressed per game tick. */
public final class SmoothMouseController {
   private double yawVelocity;
   private double pitchVelocity;

   public double[] step(float yaw, float pitch, float targetYaw, float targetPitch,
                        float yawMaximum, float pitchMaximum, float yawMinimum, float pitchMinimum,
                        float acceleration, float mouseStep) {
      return this.step(yaw, pitch, targetYaw, targetPitch, yawMaximum, pitchMaximum, yawMinimum, pitchMinimum,
         acceleration, mouseStep, 1.0F);
   }

   public double[] step(float yaw, float pitch, float targetYaw, float targetPitch,
                        float yawMaximum, float pitchMaximum, float yawMinimum, float pitchMinimum,
                        float acceleration, float mouseStep, float tickDelta) {
      if (tickDelta <= 0.0F) return new double[]{yaw, pitch};
       double yawDelta = Mth.wrapDegrees(targetYaw - yaw);
       double pitchDelta = Math.clamp(targetPitch, -90.0F, 90.0F) - pitch;
       this.yawVelocity = velocity(this.yawVelocity, yawDelta, yawMaximum, yawMinimum, acceleration, mouseStep, tickDelta, 40.0F);
       this.pitchVelocity = velocity(this.pitchVelocity, pitchDelta, pitchMaximum, pitchMinimum, acceleration, mouseStep, tickDelta, 32.0F);
       return new double[]{yaw + this.yawVelocity * tickDelta, pitch + this.pitchVelocity * tickDelta};
   }

   public double[] step(float yaw, float pitch, float targetYaw, float targetPitch,
                        float yawMaximum, float pitchMaximum, float yawMinimum, float pitchMinimum,
                        float acceleration, float deceleration, float slowdownAngle, float mouseStep, float tickDelta) {
      return this.step(yaw, pitch, targetYaw, targetPitch, yawMaximum, pitchMaximum, yawMinimum, pitchMinimum,
         acceleration, acceleration, deceleration, deceleration, slowdownAngle, mouseStep, tickDelta);
   }

   public double[] step(float yaw, float pitch, float targetYaw, float targetPitch,
                        float yawMaximum, float pitchMaximum, float yawMinimum, float pitchMinimum,
                        float yawAcceleration, float yawDeceleration, float pitchAcceleration, float pitchDeceleration,
                        float slowdownAngle, float mouseStep, float tickDelta) {
      if (tickDelta <= 0.0F) return new double[]{yaw, pitch};
      double yawDelta = Mth.wrapDegrees(targetYaw - yaw);
      double pitchDelta = Math.clamp(targetPitch, -90.0F, 90.0F) - pitch;
      float responseScale = Math.clamp(slowdownAngle, 5.0F, 180.0F) / 75.0F;
      this.yawVelocity = velocity(this.yawVelocity, yawDelta, yawMaximum, yawMinimum,
         yawAcceleration, yawDeceleration, mouseStep, tickDelta, 40.0F * responseScale);
      this.pitchVelocity = velocity(this.pitchVelocity, pitchDelta, pitchMaximum, pitchMinimum,
         pitchAcceleration, pitchDeceleration, mouseStep, tickDelta, 32.0F * responseScale);
      return new double[]{yaw + this.yawVelocity * tickDelta, pitch + this.pitchVelocity * tickDelta};
   }

   private static double velocity(double previous, double delta, float maximum, float minimum,
                                   float acceleration, float deceleration, float mouseStep, float tickDelta, float referenceSpeed) {
      if (maximum <= 0.0F || delta == 0.0) {
         return 0.0;
      }
      // Adjust both response and cap: increasing a slider also speeds up small-angle tracking.
      double response = -Math.expm1(Math.log(0.58) * maximum / referenceSpeed * tickDelta);
      double desired = Math.clamp(delta * response / tickDelta, -maximum, maximum);
      if (Math.abs(desired) < minimum) {
         desired = Math.copySign(Math.min(minimum, maximum), delta);
      }
      boolean braking = previous * desired < 0.0 || Math.abs(desired) < Math.abs(previous);
      float rate = braking ? deceleration : acceleration;
      double change = Math.max(mouseStep, rate > 0.0F ? rate : maximum * 0.2F) * tickDelta;
      double velocity = Math.clamp(desired, previous - change, previous + change);
      velocity = Math.clamp(velocity, -maximum, maximum);
      return delta >= 0.0 ? Math.clamp(velocity, 0.0, delta / tickDelta) : Math.clamp(velocity, delta / tickDelta, 0.0);
   }

   private static double velocity(double previous, double delta, float maximum, float minimum,
                                   float acceleration, float mouseStep, float tickDelta, float referenceSpeed) {
      if (maximum <= 0.0F || delta == 0.0) {
         return 0.0;
      }
       // Adjust both response and cap: increasing a slider also speeds up small-angle tracking.
       double response = -Math.expm1(Math.log(0.58) * maximum / referenceSpeed * tickDelta);
       double desired = Math.clamp(delta * response / tickDelta, -maximum, maximum);
      if (Math.abs(desired) < minimum) {
         desired = Math.copySign(Math.min(minimum, maximum), delta);
      }
       double change = Math.max(mouseStep, acceleration > 0.0F ? acceleration : maximum * 0.2) * tickDelta;
      double velocity = Math.clamp(desired, previous - change, previous + change);
      velocity = Math.clamp(velocity, -maximum, maximum);
       return delta >= 0.0 ? Math.clamp(velocity, 0.0, delta / tickDelta) : Math.clamp(velocity, delta / tickDelta, 0.0);
   }

   public void reset() {
      this.yawVelocity = this.pitchVelocity = 0.0;
   }
}
