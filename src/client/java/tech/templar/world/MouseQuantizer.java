package tech.templar.world;

/** Accumulates mouse counts and fractional speed allowances independently of update frequency. */
public final class MouseQuantizer {
   private double remainderYaw;
   private double remainderPitch;
   private double yawBudget;
   private double pitchBudget;
   private float expectedYaw;
   private float expectedPitch;
   private boolean initialized;

   private void sync(float yaw, float pitch) {
      if (!this.initialized || Math.hypot(yaw - this.expectedYaw, pitch - this.expectedPitch) > 0.001) {
         this.expectedYaw = yaw;
         this.expectedPitch = pitch;
          this.remainderYaw = this.remainderPitch = 0.0;
          this.yawBudget = this.pitchBudget = 0.0;
         this.initialized = true;
      }
   }

   private static float bounded(double delta, float step, int limit) {
      long counts = Math.round(delta / step);
      return Math.clamp(counts, -limit, limit) * step;
   }

   private static float boundedPitchCounts(double delta, float step, float pitch, int limit) {
      int minimum = Math.max(-limit, (int)Math.ceil((-90.0 - pitch) / step));
      int maximumCount = Math.min(limit, (int)Math.floor((90.0 - pitch) / step));
       return Math.clamp(Math.round(delta / step), minimum, maximumCount) * step;
   }

   private static int availableCounts(double budget, float step, float maximum) {
      return maximum <= 0.0F ? 0 : Math.max(0, (int)Math.floor((budget + step * 0.5) / step));
   }

   public float[] moveDelta(float yaw, float pitch, double yawDelta, double pitchDelta,
                            float step, float yawLimit, float pitchLimit) {
      this.sync(yaw, pitch);
       this.remainderYaw += yawDelta;
       this.remainderPitch += pitchDelta;
       // Carry fractional speed allowances as well as mouse counts. Flooring every frame loses
       // motion at low FPS, while a sub-count per-frame limit would otherwise stall at high FPS.
       double yawAllowance = Math.max(0.0F, yawLimit) + this.yawBudget;
       double pitchAllowance = Math.max(0.0F, pitchLimit) + this.pitchBudget;
       this.expectedYaw = yaw + bounded(this.remainderYaw, step, availableCounts(yawAllowance, step, yawLimit));
       this.expectedPitch = pitch + boundedPitchCounts(this.remainderPitch, step, pitch,
          availableCounts(pitchAllowance, step, pitchLimit));
       this.yawBudget = Math.clamp(yawAllowance - Math.abs(this.expectedYaw - yaw), -step * 0.5, step * 0.5);
       this.pitchBudget = Math.clamp(pitchAllowance - Math.abs(this.expectedPitch - pitch), -step * 0.5, step * 0.5);
       this.remainderYaw -= this.expectedYaw - yaw;
       this.remainderPitch -= this.expectedPitch - pitch;
       this.remainderYaw = Math.clamp(this.remainderYaw, -step, step);
       this.remainderPitch = Math.clamp(this.remainderPitch, -step, step);
      return new float[]{this.expectedYaw, this.expectedPitch};
   }

   public float[] movePolicy(float yaw, float pitch, double targetYaw, double targetPitch,
                             double desiredYaw, double desiredPitch, float step, float yawLimit, float pitchLimit) {
      double yawDelta = targetYaw - yaw;
      yawDelta -= Math.floor((yawDelta + 180.0) / 360.0) * 360.0;
      if (Math.abs(yawDelta) <= step * 0.72 && Math.abs(targetPitch - pitch) <= step * 0.72) {
         this.reset();
         return new float[]{yaw, pitch};
      }
      return this.moveDelta(yaw, pitch, desiredYaw - yaw, desiredPitch - pitch, step, yawLimit, pitchLimit);
   }

   public void reset() {
      this.initialized = false;
       this.remainderYaw = this.remainderPitch = 0.0;
       this.yawBudget = this.pitchBudget = 0.0;
   }
}
