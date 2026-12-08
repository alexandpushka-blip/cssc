package tech.templar.world;

import net.minecraft.world.phys.Vec3;

/**
 * Builds a complete rotation request. The request is immutable after apply,
 * so combat modules can safely rebuild it every tick without leaking state
 * into the previous owner. Speeds are degrees per game tick, independent of render update frequency.
 */
public final class RotationBuilder {
   public enum Profile {
      MOUSE,
      LINEAR,
      EASE_OUT,
      EASE_IN,
      EASE_IN_OUT,
      CUBIC,
      QUINTIC,
      EXPONENTIAL,
      CIRCULAR,
      LOGARITHMIC,
      CRITICAL,
      SMOOTH,
      SPRING,
      ADAPTIVE,
      SINE,
      DROID
   }

   public record Request(
      Rotation target,
      Vec3 point,
      Object owner,
      float yawSpeed,
      float pitchSpeed,
      float minYawSpeed,
      float minPitchSpeed,
      float yawReturnSpeed,
      float pitchReturnSpeed,
      float yawAcceleration,
      float pitchAcceleration,
      float yawDeceleration,
      float pitchDeceleration,
      float slowdownAngle,
      float snapThreshold,
      float mouseStepScale,
      float yawMotionOffset,
      float pitchMotionOffset,
      int timeout,
      int priority,
      Profile profile,
      boolean quantize,
      boolean clientRotation,
      boolean tickBased,
      boolean preview,
      String previewLabel,
      AimRotationController aimController
   ) {
   }

   private Rotation target;
   private Vec3 point;
   private Object owner;
   private float yawSpeed = 180.0F;
   private float pitchSpeed = 180.0F;
   private float minYawSpeed;
   private float minPitchSpeed;
   private float yawReturnSpeed = 180.0F;
   private float pitchReturnSpeed = 180.0F;
   private float yawAcceleration = 180.0F;
   private float pitchAcceleration = 180.0F;
   private float yawDeceleration = 180.0F;
   private float pitchDeceleration = 180.0F;
   private float slowdownAngle = 75.0F;
   private float snapThreshold = 0.35F;
   private float mouseStepScale = 1.0F;
   private float yawMotionOffset;
   private float pitchMotionOffset;
   private int timeout = 2;
   private int priority;
   private Profile profile = Profile.EASE_OUT;
   private boolean quantize;
   private boolean clientRotation;
   private boolean preview;
   private String previewLabel = "Rotation";
   private AimRotationController aimController;

   private RotationBuilder(Rotation target, Vec3 point) {
      this.target = target;
      this.point = point;
   }

   public static RotationBuilder to(Rotation target) {
      return new RotationBuilder(target, null);
   }

   public static RotationBuilder to(Vec3 point) {
      return new RotationBuilder(new Rotation(point), point);
   }

   public RotationBuilder target(Rotation target) {
      this.target = target;
      this.point = null;
      return this;
   }

   public RotationBuilder point(Vec3 point) {
      this.point = point;
      this.target = point == null ? null : new Rotation(point);
      return this;
   }

   public RotationBuilder owner(Object owner) {
      this.owner = owner;
      return this;
   }

   public RotationBuilder speed(float yaw, float pitch) {
      this.yawSpeed = nonNegative(yaw);
      this.pitchSpeed = nonNegative(pitch);
      return this;
   }

   public RotationBuilder speed(float speed) {
      return this.speed(speed, speed);
   }

   public RotationBuilder minSpeed(float yaw, float pitch) {
      this.minYawSpeed = nonNegative(yaw);
      this.minPitchSpeed = nonNegative(pitch);
      return this;
   }

   public RotationBuilder minSpeed(float speed) {
      return this.minSpeed(speed, speed);
   }

   public RotationBuilder returnSpeed(float yaw, float pitch) {
      this.yawReturnSpeed = nonNegative(yaw);
      this.pitchReturnSpeed = nonNegative(pitch);
      return this;
   }

   public RotationBuilder returnSpeed(float speed) {
      return this.returnSpeed(speed, speed);
   }

   public RotationBuilder acceleration(float acceleration) {
      return this.acceleration(acceleration, acceleration);
   }

   public RotationBuilder acceleration(float yaw, float pitch) {
      this.yawAcceleration = nonNegative(yaw);
      this.pitchAcceleration = nonNegative(pitch);
      return this;
   }

   public RotationBuilder deceleration(float deceleration) {
      return this.deceleration(deceleration, deceleration);
   }

   public RotationBuilder deceleration(float yaw, float pitch) {
      this.yawDeceleration = nonNegative(yaw);
      this.pitchDeceleration = nonNegative(pitch);
      return this;
   }

   public RotationBuilder slowdownAngle(float angle) {
      this.slowdownAngle = Float.isFinite(angle) ? Math.clamp(angle, 5.0F, 180.0F) : 75.0F;
      return this;
   }

   public RotationBuilder snapThreshold(float threshold) {
      this.snapThreshold = Float.isFinite(threshold) ? Math.clamp(threshold, 0.01F, 5.0F) : 0.35F;
      return this;
   }

   public RotationBuilder mouseStepScale(float scale) {
      this.mouseStepScale = Float.isFinite(scale) ? Math.clamp(scale, 0.25F, 4.0F) : 1.0F;
      return this;
   }

   public RotationBuilder timeout(int timeout) {
      this.timeout = Math.max(0, timeout);
      return this;
   }

   /** Apply bounded micro-movements after the main smoothing, before mouse quantization. */
   public RotationBuilder motionOffset(float yaw, float pitch) {
      this.yawMotionOffset = Float.isFinite(yaw) ? Math.clamp(yaw, -30.0F, 30.0F) : 0.0F;
      this.pitchMotionOffset = Float.isFinite(pitch) ? Math.clamp(pitch, -30.0F, 30.0F) : 0.0F;
      return this;
   }

   public RotationBuilder priority(int priority) {
      this.priority = priority;
      return this;
   }

    public RotationBuilder profile(Profile profile) {
      this.profile = profile == null ? Profile.EASE_OUT : profile;
       return this;
    }

   public RotationBuilder droid(DroidRotationController controller) {
      this.aimController = controller;
      this.profile = Profile.DROID;
      return this;
   }

   public RotationBuilder clientRotation(boolean clientRotation) {
      this.clientRotation = clientRotation;
      return this;
   }

   public RotationBuilder silent() {
      this.clientRotation = false;
      return this;
   }

   public RotationBuilder quantize(boolean quantize) {
      this.quantize = quantize;
      return this;
   }

   /** Compatibility alias for the previous builder API. */
   public RotationBuilder mouseStep() {
      return this.quantize(true);
   }

   public RotationBuilder preview(String label) {
      this.preview = true;
      if (label != null && !label.isBlank()) {
         this.previewLabel = label;
      }
      return this;
   }

   public RotationBuilder preview(boolean enabled) {
      this.preview = enabled;
      return this;
   }

   public Request request() {
      return new Request(
         this.target,
         this.point,
         this.owner,
         this.yawSpeed,
         this.pitchSpeed,
         Math.min(this.minYawSpeed, this.yawSpeed),
         Math.min(this.minPitchSpeed, this.pitchSpeed),
         this.yawReturnSpeed,
         this.pitchReturnSpeed,
         this.yawAcceleration,
         this.pitchAcceleration,
         this.yawDeceleration,
         this.pitchDeceleration,
         this.slowdownAngle,
         this.snapThreshold,
         this.mouseStepScale,
         this.yawMotionOffset,
         this.pitchMotionOffset,
         this.timeout,
         this.priority,
         this.profile,
         this.quantize,
         this.clientRotation,
         true,
         this.preview,
         this.previewLabel,
         this.aimController
      );
   }

   public boolean apply() {
      return this.target != null && RotationHandler.submit(this.request());
   }

   private static float nonNegative(float value) {
      return Float.isFinite(value) ? Math.max(0.0F, value) : 0.0F;
   }
}
