package tech.templar.world;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.UpdateEvent;
import tech.templar.base.event.WorldRenderEvent;
import tech.templar.features.module.combat.Aura;
import tech.templar.render.BlurAware;
import tech.templar.render.RenderGlowingUtil;
import tech.templar.ui.ThemeManager;
import tech.templar.util.system.CurrentTask;

import java.util.function.DoubleSupplier;
import lombok.Generated;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class RotationHandler implements Listener, BlurAware {
   public static RotationHandler instance;
   public CurrentTask currentTask = CurrentTask.IDLE;
   public float currentYawSpeed;
   public float currentPitchSpeed;
   public float currentYawReturnSpeed;
   public float currentPitchReturnSpeed;
   public int currentPriority;
   public Object priorityOwner;
   public int currentTimeout;
   public int idleTicks;
   public Rotation targetRotation;
   public boolean silentRotation;
   public LocalPlayer rotationPlayer;
   public float currentMinYawSpeed;
   public float currentMinPitchSpeed;
   public float currentAcceleration = 180.0F;
   public float currentYawAcceleration = 180.0F;
   public float currentPitchAcceleration = 180.0F;
   public float currentYawDeceleration = 180.0F;
   public float currentPitchDeceleration = 180.0F;
   public float currentSlowdownAngle = 75.0F;
   public float currentSnapThreshold = 0.35F;
   public float currentMouseStepScale = 1.0F;
   public float currentYawVelocity;
   public float currentPitchVelocity;
   public RotationBuilder.Profile currentProfile = RotationBuilder.Profile.EASE_OUT;
   public boolean quantized;
   private boolean tickBased;
   // Keep pre-existing callers on their original dynamics; only Aura's Builder opts in.
   private boolean builderDynamics;
   private long lastRotationNanos;
   private long lastRequestNanos;
   public boolean previewEnabled;
   public String previewLabel = "Rotation";
   public Vec3 previewPoint;
   private final MouseQuantizer mouseQuantizer = new MouseQuantizer();
   private final SmoothMouseController smoothMouseController = new SmoothMouseController();
   private float yawMotionOffset;
   private float pitchMotionOffset;
   private float appliedYawMotionOffset;
    private float appliedPitchMotionOffset;
    private AimRotationController aimController;

   public RotationHandler() {
      EventBus.register(this);
   }

   public static RotationHandler getInstance() {
      if (instance == null) {
         new RotationResolver();
         instance = new RotationHandler();
      }

      return instance;
   }

   public static RotationBuilder builder(Rotation target) {
      return RotationBuilder.to(target);
   }

   public static RotationBuilder builder(net.minecraft.world.phys.Vec3 point) {
      return RotationBuilder.to(point);
   }

   public static boolean submit(RotationBuilder.Request request) {
       if (request == null || request.target() == null
           || request.profile() == RotationBuilder.Profile.DROID && request.aimController() == null) {
         return false;
      }

      RotationHandler handler = getInstance();
      if (!handler.prepareRotationUpdate()) {
         return false;
      }

      boolean sameOwner = handler.priorityOwner != null && handler.priorityOwner == request.owner();
      if (!sameOwner && handler.currentPriority() > request.priority()) {
         return false;
      }

      boolean leavingSilentRotation = handler.setSilentRotation(!request.clientRotation());
      boolean ownerChanged = handler.priorityOwner != request.owner();
      boolean builderDynamics = request.tickBased() && request.owner() instanceof Aura;
       boolean resetController = ownerChanged || !handler.isRotating()
          || handler.currentProfile != request.profile() || handler.quantized != request.quantize()
           || handler.tickBased != request.tickBased() || handler.builderDynamics != builderDynamics
           || handler.aimController != request.aimController();
      handler.currentYawSpeed = request.yawSpeed();
      handler.currentPitchSpeed = request.pitchSpeed();
      handler.currentMinYawSpeed = request.minYawSpeed();
      handler.currentMinPitchSpeed = request.minPitchSpeed();
      handler.currentYawReturnSpeed = request.yawReturnSpeed();
      handler.currentPitchReturnSpeed = request.pitchReturnSpeed();
       handler.currentAcceleration = request.yawAcceleration();
       handler.currentYawAcceleration = request.yawAcceleration();
       handler.currentPitchAcceleration = request.pitchAcceleration();
       handler.currentYawDeceleration = request.yawDeceleration();
       handler.currentPitchDeceleration = request.pitchDeceleration();
       handler.currentSlowdownAngle = request.slowdownAngle();
       handler.currentSnapThreshold = request.snapThreshold();
       handler.currentMouseStepScale = request.mouseStepScale();
      handler.currentTimeout = request.timeout();
      handler.currentPriority = request.priority();
      handler.priorityOwner = request.owner();
      handler.currentProfile = request.profile();
       handler.quantized = request.quantize();
        handler.tickBased = request.tickBased();
        handler.builderDynamics = builderDynamics;
       handler.lastRequestNanos = System.nanoTime();
      handler.previewEnabled = request.preview();
      handler.previewLabel = request.previewLabel();
      handler.previewPoint = request.point();
      handler.currentTask = CurrentTask.AIM;
      handler.targetRotation = request.target();
       if (resetController) {
          handler.resetControllers();
       }
       handler.aimController = request.aimController();
      handler.yawMotionOffset = request.yawMotionOffset();
      handler.pitchMotionOffset = request.pitchMotionOffset();
      handler.updateRotation(request.target(), request.yawSpeed(), request.pitchSpeed());
      if (leavingSilentRotation) {
         handler.syncPlayerVisualRotationState();
      }
      return true;
   }

   public static double direction(float rotationYaw, float moveForward, float moveStrafing) {
      if (moveForward < 0.0F) {
         rotationYaw += 180.0F;
      }

      float forward = 1.0F;
      if (moveForward < 0.0F) {
         forward = -0.5F;
      }

      if (moveForward > 0.0F) {
         forward = 0.5F;
      }

      if (moveStrafing > 0.0F) {
         rotationYaw -= 90.0F * forward;
      }

      if (moveStrafing < 0.0F) {
         rotationYaw += 90.0F * forward;
      }

      return Math.toRadians(rotationYaw);
   }

   public void resetRotation() {
      if (this.builderDynamics && !this.silentRotation) {
         this.stopRotation();
         return;
      }
      Rotation target = new Rotation(RotationResolver.getFreeYaw(), RotationResolver.getFreePitch());
      if (this.updateRotation(target, this.currentYawReturnSpeed(), this.currentPitchReturnSpeed())) {
         if (this.quantized) {
            RotationResolver.setFreeYaw(mc.player.getYRot());
            RotationResolver.setFreePitch(mc.player.getXRot());
         } else {
            this.snapPlayerRotation(target);
         }
         this.stopRotation();
      }
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof UpdateEvent && this.prepareRotationUpdate()) {
         boolean timedOut = this.tickBased
             ? System.nanoTime() - this.lastRequestNanos > (this.builderDynamics
                ? Math.max(1L, this.currentTimeout) : this.currentTimeout + 1L) * 50_000_000L
            : this.idleTicks() > this.currentTimeout() + 1;
         if (this.currentTask().equals(CurrentTask.AIM) && timedOut) {
             this.currentTask(CurrentTask.RESET);
             this.lastRotationNanos = 0L;
         }

         if (this.currentTask().equals(CurrentTask.RESET)) {
            this.resetRotation();
         }

         this.idleTicks++;
      }

       if (event instanceof WorldRenderEvent) {
          this.drawPreviewWorld();
       }
   }

   private boolean canDrawPreview() {
      return this.previewEnabled && this.isRotating() && this.targetRotation != null
         && mc.player != null && mc.level != null;
   }

    private void drawPreviewWorld() {
      if (!this.canDrawPreview()) {
         return;
      }

      Vec3 eye = mc.player.getEyePosition();
      Vec3 target = this.previewPoint != null ? this.previewPoint : eye.add(this.targetRotation.toVector().scale(3.0));
      Vec3 current = eye.add(new Rotation(mc.player).toVector().scale(eye.distanceTo(target)));
      int primary = RenderGlowingUtil.withAlpha(ThemeManager.primary(), 0.85F);
      int secondary = RenderGlowingUtil.withAlpha(ThemeManager.secondary(), 0.65F);
      RenderGlowingUtil.begin();
      RenderGlowingUtil.glowPoint(target.x, target.y, target.z, 0.1F, primary);
      RenderGlowingUtil.glowPoint(current.x, current.y, current.z, 0.06F, secondary);
      RenderGlowingUtil.glowBeam(current.x, current.y, current.z, target.x, target.y, target.z, 0.008F, secondary);
      RenderGlowingUtil.flush(RenderGlowingUtil.BLOOM, true);
   }

   public static void update(
      Rotation target,
      float yawSpeed,
      float pitchSpeed,
      DoubleSupplier yawReturnSpeed,
      DoubleSupplier pitchReturnSpeed,
      int timeout,
      int priority,
      boolean clientRotation
   ) {
      submit(new RotationBuilder.Request(
         target,
         null,
         null,
         yawSpeed,
         pitchSpeed,
         0.0F,
         0.0F,
         (float)yawReturnSpeed.getAsDouble(),
          (float)pitchReturnSpeed.getAsDouble(),
           180.0F,
           180.0F,
           180.0F,
           180.0F,
           75.0F,
           0.35F,
           1.0F,
           0.0F,
           0.0F,
            timeout,
         priority,
         RotationBuilder.Profile.LINEAR,
          false,
          clientRotation,
          false,
          false,
          "Rotation",
          null
      ));
   }

   public static void update(
      Object owner,
      Rotation target,
      float yawSpeed,
      float pitchSpeed,
      float yawReturnSpeed,
      float pitchReturnSpeed,
      int timeout,
      int priority,
      boolean clientRotation
   ) {
      submit(new RotationBuilder.Request(
         target,
         null,
         owner,
         yawSpeed,
         pitchSpeed,
         0.0F,
         0.0F,
         yawReturnSpeed,
          pitchReturnSpeed,
           180.0F,
           180.0F,
           180.0F,
           180.0F,
           75.0F,
           0.35F,
           1.0F,
           0.0F,
           0.0F,
            timeout,
         priority,
         RotationBuilder.Profile.LINEAR,
          false,
          clientRotation,
          false,
          false,
          "Rotation",
          null
      ));
   }

   public static void update(
      Rotation target, float yawSpeed, float pitchSpeed, float yawReturnSpeed, float pitchReturnSpeed, int timeout, int priority, boolean clientRotation
   ) {
      update(null, target, yawSpeed, pitchSpeed, yawReturnSpeed, pitchReturnSpeed, timeout, priority, clientRotation);
   }

   public static void release(Object owner) {
      RotationHandler instance = getInstance();
      if (instance.priorityOwner == owner) {
         instance.priorityOwner = null;
         instance.currentPriority(0);
         if (instance.builderDynamics && instance.tickBased && instance.currentTimeout == 0) {
            instance.currentTask(CurrentTask.RESET);
         }
      }
   }

   public static void update(Rotation targetRotation, float turnSpeed, DoubleSupplier returnSpeed, int timeout, int priority) {
      update(targetRotation, turnSpeed, turnSpeed, returnSpeed, returnSpeed, timeout, priority, false);
   }

   public static void update(Rotation targetRotation, float turnSpeed, float returnSpeed, int timeout, int priority) {
      update(targetRotation, turnSpeed, turnSpeed, () -> returnSpeed, () -> returnSpeed, timeout, priority, false);
   }

   public static void update(Rotation targetRotation, float yawSpeed, float pitchSpeed, DoubleSupplier returnSpeed, int timeout, int priority) {
      update(targetRotation, yawSpeed, pitchSpeed, returnSpeed, returnSpeed, timeout, priority, false);
   }

    public boolean updateRotation(Rotation targetRotation, float yawSpeed, float pitchSpeed) {
       if (this.currentProfile == RotationBuilder.Profile.DROID && this.aimController != null
         && this.currentTask == CurrentTask.AIM && mc.player != null) {
          AimRotationController.Output output = this.aimController.rotate(mc.player.getYRot(), mc.player.getXRot(),
            this.rotationTickDelta(), this.mouseQuantizer, tech.templar.util.math.GetFixRotateUtil.getGCDValue(), yawSpeed, pitchSpeed);
         mc.player.setYRot(output.yaw());
         mc.player.setXRot(output.pitch());
         this.targetRotation = new Rotation(output.targetYaw(), output.targetPitch());
         this.currentYawSpeed = output.effectiveYawLimit();
         this.currentPitchSpeed = output.effectivePitchLimit();
          this.currentYawVelocity = this.aimController.yawVelocity();
          this.currentPitchVelocity = this.aimController.pitchVelocity();
         this.idleTicks(0);
         return output.insideHitbox();
      }
       if (!this.builderDynamics) {
         return this.updateLegacyRotation(targetRotation, yawSpeed, pitchSpeed);
      }
      if (mc.player == null) {
         return false;
      }

       float actualYaw = mc.player.getYRot();
       float actualPitch = mc.player.getXRot();
       // Keep the main controller independent of jitter; otherwise it damps and
       // counter-steers every micro-movement, especially with slow tracking speeds.
       float currentYaw = actualYaw - this.appliedYawMotionOffset;
       float currentPitch = Mth.clamp(actualPitch - this.appliedPitchMotionOffset, -90.0F, 90.0F);
       float yawDelta = Mth.wrapDegrees(targetRotation.getYaw() - currentYaw);
       float targetPitch = Mth.clamp(targetRotation.getPitch(), -90.0F, 90.0F);
       float pitchDelta = targetPitch - currentPitch;
      boolean returning = this.currentTask == CurrentTask.RESET;
       float yawLimit = returning ? this.currentYawReturnSpeed : yawSpeed;
       float pitchLimit = returning ? this.currentPitchReturnSpeed : pitchSpeed;
       float tickDelta = this.rotationTickDelta();
       if (tickDelta <= 0.0F) return false;
       float mouseStep = Math.max(1.0E-4F, tech.templar.util.math.GetFixRotateUtil.getGCDValue() * this.currentMouseStepScale);
      double desiredYaw;
      double desiredPitch;
      if (this.currentProfile == RotationBuilder.Profile.MOUSE) {
          double[] smoothed = this.smoothMouseController.step(currentYaw, currentPitch,
             targetRotation.getYaw(), targetPitch, yawLimit, pitchLimit,
              returning ? 0.0F : this.currentMinYawSpeed, returning ? 0.0F : this.currentMinPitchSpeed,
               this.currentYawAcceleration, this.currentYawDeceleration,
               this.currentPitchAcceleration, this.currentPitchDeceleration, this.currentSlowdownAngle,
               this.quantized ? mouseStep : 0.0F, tickDelta);
         desiredYaw = smoothed[0];
         desiredPitch = smoothed[1];
      } else {
           float yawStep = this.nextStep(yawDelta, yawLimit, returning ? 0.0F : this.currentMinYawSpeed,
              this.currentYawAcceleration, this.currentYawDeceleration, true, tickDelta);
           float pitchStep = this.nextStep(pitchDelta, pitchLimit, returning ? 0.0F : this.currentMinPitchSpeed,
              this.currentPitchAcceleration, this.currentPitchDeceleration, false, tickDelta);
          desiredYaw = currentYaw + yawStep;
          desiredPitch = Mth.clamp(currentPitch + pitchStep, -90.0F, 90.0F);
      }
       if (!this.quantized && Math.abs(yawDelta) <= Math.min(this.snapThreshold(), yawLimit * tickDelta)
           && Math.abs(pitchDelta) <= Math.min(this.snapThreshold(), pitchLimit * tickDelta)) {
          desiredYaw = this.closestEquivalentYaw(targetRotation.getYaw(), currentYaw);
          desiredPitch = targetPitch;
          this.currentYawVelocity = 0.0F;
          this.currentPitchVelocity = 0.0F;
       }

       float fade = (float)Math.exp(-tickDelta * 0.35F);
       float offsetYaw = returning ? this.appliedYawMotionOffset * fade : this.yawMotionOffset;
       float offsetPitch = returning ? this.appliedPitchMotionOffset * fade : this.pitchMotionOffset;
       offsetPitch = Mth.clamp(offsetPitch, -90.0F - (float)desiredPitch, 90.0F - (float)desiredPitch);
       double baseYawStep = desiredYaw - currentYaw;
       double basePitchStep = desiredPitch - currentPitch;
       double totalYawStep = Math.clamp(desiredYaw + offsetYaw - actualYaw, -yawLimit * tickDelta, yawLimit * tickDelta);
       double totalPitchStep = Math.clamp(desiredPitch + offsetPitch - actualPitch, -pitchLimit * tickDelta, pitchLimit * tickDelta);
       // Carry only the part of the offset that fits the speed budget. This avoids
       // drift when motion and the main turn compete for a small per-frame limit.
       this.appliedYawMotionOffset += (float)(totalYawStep - baseYawStep);
       this.appliedPitchMotionOffset += (float)(totalPitchStep - basePitchStep);
       desiredYaw = actualYaw + totalYawStep;
       desiredPitch = Math.clamp(actualPitch + totalPitchStep, -90.0, 90.0);
       float yaw = (float)desiredYaw;
       float pitch = (float)desiredPitch;
       if (this.quantized) {
          float[] quantizedRotation = this.mouseQuantizer.movePolicy(actualYaw, actualPitch,
             targetRotation.getYaw() + offsetYaw, Mth.clamp(targetPitch + offsetPitch, -90.0F, 90.0F),
             desiredYaw, desiredPitch, mouseStep, yawLimit * tickDelta, pitchLimit * tickDelta);
          yaw = quantizedRotation[0];
          pitch = quantizedRotation[1];
       }

      mc.player.setYRot(yaw);
      mc.player.setXRot(pitch);
      this.idleTicks(0);
      float remainingYaw = Mth.wrapDegrees(targetRotation.getYaw() - yaw);
       float remainingPitch = targetPitch - pitch;
      return Math.abs(remainingYaw) <= this.snapThreshold() && Math.abs(remainingPitch) <= this.snapThreshold();
   }

   private boolean updateLegacyRotation(Rotation targetRotation, float yawSpeed, float pitchSpeed) {
      if (mc.player == null) {
         return false;
      }

      float currentYaw = mc.player.getYRot();
      float currentPitch = mc.player.getXRot();
      float yawDelta = Mth.wrapDegrees(targetRotation.getYaw() - currentYaw);
      float pitchDelta = targetRotation.getPitch() - currentPitch;
      boolean returning = this.currentTask == CurrentTask.RESET;
       float yawLimit = returning ? this.currentYawReturnSpeed : yawSpeed;
       float pitchLimit = returning ? this.currentPitchReturnSpeed : pitchSpeed;
       float tickDelta = this.rotationTickDelta();
       if (tickDelta <= 0.0F) return false;
      float mouseStep = Math.max(1.0E-4F, tech.templar.util.math.GetFixRotateUtil.getGCDValue());
      double desiredYaw;
      double desiredPitch;
      if (this.currentProfile == RotationBuilder.Profile.MOUSE) {
         double[] smoothed = this.smoothMouseController.step(currentYaw, currentPitch,
            targetRotation.getYaw(), targetRotation.getPitch(), yawLimit, pitchLimit,
             returning ? 0.0F : this.currentMinYawSpeed, returning ? 0.0F : this.currentMinPitchSpeed,
             this.currentAcceleration, this.quantized ? mouseStep : 0.0F, tickDelta);
         desiredYaw = smoothed[0];
         desiredPitch = smoothed[1];
      } else {
         float yawStep = this.nextStep(Math.abs(yawDelta), yawLimit, returning ? 0.0F : this.currentMinYawSpeed, true, tickDelta);
         float pitchStep = this.nextStep(Math.abs(pitchDelta), pitchLimit, returning ? 0.0F : this.currentMinPitchSpeed, false, tickDelta);
         desiredYaw = currentYaw + Math.copySign(Math.min(Math.abs(yawDelta), yawStep), yawDelta);
         desiredPitch = Mth.clamp(currentPitch + Math.copySign(Math.min(Math.abs(pitchDelta), pitchStep), pitchDelta), -90.0F, 90.0F);
      }
      float yaw = (float)desiredYaw;
      float pitch = (float)desiredPitch;
      if (this.quantized) {
          float[] quantizedRotation = this.mouseQuantizer.movePolicy(currentYaw, currentPitch,
                targetRotation.getYaw(), Mth.clamp(targetRotation.getPitch(), -90.0F, 90.0F),
                desiredYaw, desiredPitch, mouseStep, yawLimit * tickDelta, pitchLimit * tickDelta);
         yaw = quantizedRotation[0];
         pitch = quantizedRotation[1];
       } else if (Math.abs(yawDelta) <= Math.min(this.snapThreshold(), yawLimit * tickDelta)
          && Math.abs(pitchDelta) <= Math.min(this.snapThreshold(), pitchLimit * tickDelta)) {
         yaw = this.closestEquivalentYaw(targetRotation.getYaw(), currentYaw);
         pitch = Mth.clamp(targetRotation.getPitch(), -90.0F, 90.0F);
         this.currentYawVelocity = 0.0F;
         this.currentPitchVelocity = 0.0F;
      }

      mc.player.setYRot(yaw);
      mc.player.setXRot(pitch);
      this.idleTicks(0);
      float remainingYaw = Mth.wrapDegrees(targetRotation.getYaw() - yaw);
      float remainingPitch = targetRotation.getPitch() - pitch;
      return Math.abs(remainingYaw) <= this.snapThreshold() && Math.abs(remainingPitch) <= this.snapThreshold();
   }

   private float rotationTickDelta() {
      long now = System.nanoTime();
      float elapsed = this.lastRotationNanos == 0L ? 1.0F / 12.0F
         : Math.clamp((float)((now - this.lastRotationNanos) / 50_000_000.0), 0.0F, 1.0F);
      this.lastRotationNanos = now;
      return this.tickBased ? elapsed : 1.0F;
   }

   private float nextStep(float distance, float maximum, float minimum, boolean yaw, float tickDelta) {
      if (distance <= 0.0F || maximum <= 0.0F) {
         if (yaw) this.currentYawVelocity = 0.0F;
         else this.currentPitchVelocity = 0.0F;
         return 0.0F;
      }

      float factor = this.profileFactor(distance);
      float desired = Math.min(maximum, Math.max(minimum, maximum * factor));
      float velocity = yaw ? this.currentYawVelocity : this.currentPitchVelocity;
      float acceleration = this.currentAcceleration <= 0.0F ? desired : this.currentAcceleration;
       velocity = Math.clamp(approach(velocity, desired, acceleration * tickDelta), 0.0F, maximum);
      if (yaw) this.currentYawVelocity = velocity;
      else this.currentPitchVelocity = velocity;
       return Math.min(distance, velocity * tickDelta);
   }

   private float profileFactor(float distance) {
      return switch (this.currentProfile) {
          case MOUSE -> 1.0F;
         case LINEAR -> 1.0F;
         case EASE_OUT -> 0.22F + 0.78F * Math.clamp(distance / 90.0F, 0.0F, 1.0F);
           case SMOOTH, DROID -> 0.28F + 0.72F * smoothstep(Math.clamp(distance / 90.0F, 0.0F, 1.0F));
         case SPRING -> 0.18F + 0.82F * Math.clamp(distance / 48.0F, 0.0F, 1.0F);
         default -> this.builderProfileFactor(distance);
      };
   }

   private float nextStep(float delta, float maximum, float minimum, float acceleration, float deceleration,
                          boolean yaw, float tickDelta) {
      float distance = Math.abs(delta);
      if (distance <= 0.0F || maximum <= 0.0F) {
         if (yaw) this.currentYawVelocity = 0.0F;
         else this.currentPitchVelocity = 0.0F;
         return 0.0F;
      }

      float factor = this.builderProfileFactor(distance);
      float desired = Math.copySign(Math.min(maximum, Math.max(minimum, maximum * factor)), delta);
      float velocity = yaw ? this.currentYawVelocity : this.currentPitchVelocity;
      boolean braking = velocity * desired < 0.0F || Math.abs(desired) < Math.abs(velocity);
      float rate = braking ? deceleration : acceleration;
      if (rate <= 0.0F) rate = maximum;
      velocity = Math.clamp(approach(velocity, desired, rate * tickDelta), -maximum, maximum);
      float step = delta >= 0.0F ? Math.clamp(velocity * tickDelta, 0.0F, delta)
         : Math.clamp(velocity * tickDelta, delta, 0.0F);
      if (Math.abs(step) >= distance) velocity = 0.0F;
      if (yaw) this.currentYawVelocity = velocity;
      else this.currentPitchVelocity = velocity;
      return step;
   }

   private float builderProfileFactor(float distance) {
      float progress = Math.clamp(distance / this.currentSlowdownAngle, 0.0F, 1.0F);
      float value = switch (this.currentProfile) {
         case MOUSE -> 1.0F;
         case LINEAR -> 1.0F;
         case EASE_OUT -> progress * (2.0F - progress);
         case EASE_IN -> progress * progress;
         case EASE_IN_OUT -> progress < 0.5F
            ? 4.0F * progress * progress * progress
            : 1.0F - 0.5F * (float)Math.pow(-2.0F * progress + 2.0F, 3.0);
         case CUBIC -> 1.0F - (float)Math.pow(1.0F - progress, 3.0);
         case QUINTIC -> progress * progress * progress * (progress * (progress * 6.0F - 15.0F) + 10.0F);
         case EXPONENTIAL -> progress <= 0.0F ? 0.0F
            : (float)((1.0 - Math.pow(2.0, -10.0 * progress)) / (1.0 - Math.pow(2.0, -10.0)));
         case CIRCULAR -> (float)Math.sqrt(Math.max(0.0, 1.0F - (1.0F - progress) * (1.0F - progress)));
         case LOGARITHMIC -> (float)(Math.log1p(9.0 * progress) / Math.log(10.0));
         case CRITICAL -> {
            float end = 1.0F - (float)(5.0 * Math.exp(-4.0));
            yield (1.0F - (1.0F + 4.0F * progress) * (float)Math.exp(-4.0F * progress)) / end;
         }
           case SMOOTH, DROID -> progress * 0.35F + smoothstep(progress) * 0.65F;
         case SPRING -> (float)-Math.expm1(-distance / (this.currentSlowdownAngle * 0.35F));
         case ADAPTIVE -> (float)Math.sqrt(progress);
         case SINE -> (float)Math.sin(progress * Math.PI * 0.5);
      };
      return Math.clamp(value, 0.0F, 1.0F);
   }

   private float snapThreshold() {
      if (this.builderDynamics) {
         return this.quantized ? Math.max(1.0E-4F, tech.templar.util.math.GetFixRotateUtil.getGCDValue() * this.currentMouseStepScale) * 0.72F + 1.0E-4F
            : Math.clamp(this.currentSnapThreshold, 0.01F, 5.0F);
      }
      return this.quantized ? Math.max(1.0E-4F, tech.templar.util.math.GetFixRotateUtil.getGCDValue()) * 0.72F + 1.0E-4F : 0.35F;
   }

    private void resetControllers() {
      this.aimController = null;
      this.currentYawVelocity = 0.0F;
       this.currentPitchVelocity = 0.0F;
       this.lastRotationNanos = 0L;
      this.mouseQuantizer.reset();
        this.smoothMouseController.reset();
      this.yawMotionOffset = this.pitchMotionOffset = 0.0F;
      this.appliedYawMotionOffset = this.appliedPitchMotionOffset = 0.0F;
   }

   private static float approach(float current, float target, float amount) {
      if (current < target) return Math.min(target, current + amount);
      return Math.max(target, current - amount);
   }

   private static float smoothstep(float value) {
      return value * value * (3.0F - 2.0F * value);
   }

   public void snapPlayerRotation(Rotation rotation) {
      if (mc.player != null) {
         mc.player.setYRot(this.closestEquivalentYaw(rotation.getYaw(), mc.player.getYRot()));
         mc.player.setXRot(Mth.clamp(rotation.getPitch(), -90.0F, 90.0F));
      }
   }

   public void syncPlayerVisualRotationState() {
      if (mc.player != null) {
         mc.player.setOldRot();
         mc.player.xBob = mc.player.getXRot();
         mc.player.xBobO = mc.player.getXRot();
         mc.player.yBob = mc.player.getYRot();
         mc.player.yBobO = mc.player.getYRot();
      }
   }

   public float closestEquivalentYaw(float yaw, float reference) {
      return reference - Mth.wrapDegrees(reference - yaw);
   }

   public float cameraYawClosestToPlayer() {
      return mc.player == null ? Rotation.cameraYaw() : this.closestEquivalentYaw(Rotation.cameraYaw(), mc.player.getYRot());
   }

   public boolean setSilentRotation(boolean silent) {
      boolean leavingSilentRotation = this.silentRotation && !silent;
      if (silent && !this.silentRotation) {
         // Свободный обзор начинается с текущего взгляда игрока, а не с камеры:
         // камера уже может быть смещена (третье лицо, зеркалирование, интерполяция),
         // из-за чего обзор дёргался на каждом входе в silent-режим.
         LocalPlayer player = mc.player;
         if (player != null) {
            RotationResolver.setFreeYaw(Mth.wrapDegrees(player.getYRot()));
            RotationResolver.setFreePitch(player.getXRot());
         } else {
            RotationResolver.setFreeYaw(this.cameraYawClosestToPlayer());
            RotationResolver.setFreePitch(Rotation.cameraPitch());
         }
      }

      this.silentRotation = silent;
      RotationResolver.setActive(silent);
      return leavingSilentRotation;
   }

   public boolean prepareRotationUpdate() {
      if (mc.player == null) {
         this.clearRotationState(null);
         return false;
      }

      if (this.rotationPlayer != mc.player) {
         this.clearRotationState(mc.player);
      }

      return true;
   }

   public void clearRotationState(LocalPlayer player) {
      this.currentTask = CurrentTask.IDLE;
      this.currentPriority = 0;
      this.priorityOwner = null;
      this.currentTimeout = 0;
      this.idleTicks = 0;
      this.targetRotation = null;
       this.silentRotation = false;
        this.tickBased = false;
        this.builderDynamics = false;
       this.lastRequestNanos = 0L;
      this.rotationPlayer = player;
      this.previewEnabled = false;
      this.previewPoint = null;
      this.resetControllers();
      RotationResolver.setActive(false);
   }

   public static void finishCurrentRotation() {
      RotationHandler instance = getInstance();
      if (instance.prepareRotationUpdate()) {
         if (!instance.currentTask().equals(CurrentTask.IDLE)) {
            instance.snapPlayerRotation(new Rotation(RotationResolver.getFreeYaw(), RotationResolver.getFreePitch()));
            instance.stopRotation();
         }
      }
   }

   public void stopRotation() {
      if (this.prepareRotationUpdate()) {
         boolean wasSilentRotation = this.silentRotation;
         this.currentTask(CurrentTask.IDLE);
         this.currentPriority(0);
         this.priorityOwner = null;
         this.silentRotation = false;
         this.previewEnabled = false;
         this.previewPoint = null;
         this.resetControllers();
         if (wasSilentRotation && mc.player != null) {
            // Возвращая обычный обзор, тело доворачиваем туда, куда смотрел игрок:
            // иначе камера резко прыгала обратно на последнюю наводку ауры.
            this.snapPlayerRotation(new Rotation(RotationResolver.getFreeYaw(), RotationResolver.getFreePitch()));
            this.syncPlayerVisualRotationState();
         }

         RotationResolver.setActive(false);
      }
   }

   public boolean isRotating() {
      return !this.currentTask.equals(CurrentTask.IDLE);
   }

   @Generated
   public CurrentTask currentTask() {
      return this.currentTask;
   }

   @Generated
   public float currentYawSpeed() {
      return this.currentYawSpeed;
   }

   @Generated
   public float currentPitchSpeed() {
      return this.currentPitchSpeed;
   }

   @Generated
   public float currentYawReturnSpeed() {
      return this.currentYawReturnSpeed;
   }

   @Generated
   public float currentPitchReturnSpeed() {
      return this.currentPitchReturnSpeed;
   }

   @Generated
   public int currentPriority() {
      return this.currentPriority;
   }

   @Generated
   public Object priorityOwner() {
      return this.priorityOwner;
   }

   @Generated
   public int currentTimeout() {
      return this.currentTimeout;
   }

   @Generated
   public int idleTicks() {
      return this.idleTicks;
   }

   @Generated
   public Rotation targetRotation() {
      return this.targetRotation;
   }

   @Generated
   public boolean silentRotation() {
      return this.silentRotation;
   }

   @Generated
   public LocalPlayer rotationPlayer() {
      return this.rotationPlayer;
   }

   @Generated
   public RotationHandler currentTask(CurrentTask currentTask) {
      this.currentTask = currentTask;
      return this;
   }

   @Generated
   public RotationHandler currentYawSpeed(float currentYawSpeed) {
      this.currentYawSpeed = currentYawSpeed;
      return this;
   }

   @Generated
   public RotationHandler currentPitchSpeed(float currentPitchSpeed) {
      this.currentPitchSpeed = currentPitchSpeed;
      return this;
   }

   @Generated
   public RotationHandler currentYawReturnSpeed(float currentYawReturnSpeed) {
      this.currentYawReturnSpeed = currentYawReturnSpeed;
      return this;
   }

   @Generated
   public RotationHandler currentPitchReturnSpeed(float currentPitchReturnSpeed) {
      this.currentPitchReturnSpeed = currentPitchReturnSpeed;
      return this;
   }

   @Generated
   public RotationHandler currentPriority(int currentPriority) {
      this.currentPriority = currentPriority;
      return this;
   }

   @Generated
   public RotationHandler priorityOwner(Object priorityOwner) {
      this.priorityOwner = priorityOwner;
      return this;
   }

   @Generated
   public RotationHandler currentTimeout(int currentTimeout) {
      this.currentTimeout = currentTimeout;
      return this;
   }

   @Generated
   public RotationHandler idleTicks(int idleTicks) {
      this.idleTicks = idleTicks;
      return this;
   }

   @Generated
   public RotationHandler targetRotation(Rotation targetRotation) {
      this.targetRotation = targetRotation;
      return this;
   }

   @Generated
   public RotationHandler silentRotation(boolean silentRotation) {
      this.silentRotation = silentRotation;
      return this;
   }

   @Generated
   public RotationHandler rotationPlayer(LocalPlayer rotationPlayer) {
      this.rotationPlayer = rotationPlayer;
      return this;
   }
}
