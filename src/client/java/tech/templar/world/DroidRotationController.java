package tech.templar.world;

import java.util.ArrayDeque;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Predicate;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import tech.templar.world.AimRotationController.Frame;
import tech.templar.world.AimRotationController.Output;

/** Adaptive stateful controller. Perception/intent prepare a normal RotationBuilder request;
 * RotationHandler owns motor execution, mouse quantization, and application to the player. */
public final class DroidRotationController implements AimRotationController {
   public static final double MIN_HOLD_MS = 10.0, MAX_HOLD_MS = 150.0;
   public static final float MIN_ATTACK_SPEED = 30.0F, MAX_ATTACK_SPEED = 38.0F;
   public static final float TRACKING_MAX_CHANGE = 28.0F;
   public static final double MAX_PREDICTION_BLOCKS = .24, MAX_PREDICTION_SECONDS = .085;
   public static final double MIN_FOCUS = .1, MAX_FOCUS = 1.5;
   public static final int POSITION_HISTORY = 8;
   public enum Phase { TRACKING, STABILIZING, ATTACKING, CORRECTING, RECOVERING }

   private record Position(Vec3 point, long time, int tick) { }
   public record Snapshot(Phase phase, double aimError, double boundaryError, double holdMillis, double holdTarget,
                          double stability, double reactionMillis, double focusDistance, Vec3 velocity,
                          Vec3 prediction, int samples, int switches, float speed, float targetSpeed,
                          float yawVelocity, float pitchVelocity, float yawAcceleration, float pitchAcceleration,
                          double stableMillis, long lastCorrection, boolean finalHit, boolean attackAllowed) { }

   private final DroidMultipoint multipoint = new DroidMultipoint();
   private final ContactAim contact = new ContactAim();
   private final ArrayDeque<Position> positions = new ArrayDeque<>();
   private final ArrayDeque<Double> recentHoldHistory = new ArrayDeque<>();
   private SplittableRandom random = new SplittableRandom(1L);
   private Frame frame;
   private Object target;
   private Phase phase = Phase.TRACKING;
   private long lastPrepare = Long.MIN_VALUE, lastSwitchTime = Long.MIN_VALUE, lastSampleTime = Long.MIN_VALUE;
   private long lastSelectionAttempt = Long.MIN_VALUE;
   private long lastLargeCorrection = Long.MIN_VALUE, lastAttack = Long.MIN_VALUE, lastFocusChange = Long.MIN_VALUE;
   private int lastSampleTick;
   private int switches;
   private Vec3 estimatedVelocity = Vec3.ZERO, previousDirection = Vec3.ZERO;
   private Vec3 prediction = Vec3.ZERO, targetAcceleration = Vec3.ZERO, rotateVector;
   private double movementConsistency = .5, currentHoldTime = 85.0, holdTimeTarget = 85.0;
   private double attentionStability, desiredFocusDistance = .5, focusTarget = .5;
   private double radialVelocity, previousRadialVelocity, aimError, boundaryError, stableMillis;
   private float targetYaw, targetPitch, yawVelocity, pitchVelocity, targetYawVelocity, targetPitchVelocity;
   private float yawAcceleration, pitchAcceleration, speed = 31.5F, targetSpeed = 31.5F, smoothFactor = .88F;
   private double microYaw, microPitch, microYawTarget, microPitchTarget, microYawVelocity, microPitchVelocity;
   private double overshootYaw, overshootPitch;
   private long overshootStarted = Long.MIN_VALUE;
   private boolean finalHit, attackAllowed, reversal, prepared;

   public Vec3 prepare(Frame next) {
      if (!AimRotationController.valid(next)) { this.reset(); return null; }
      if (this.target != next.target || this.lastPrepare != Long.MIN_VALUE && next.now - this.lastPrepare > 500_000_000L) {
         this.reset();
         this.target = next.target;
         this.random = new SplittableRandom(next.seed ^ 0x4E4555524FL);
         this.multipoint.reset(next.seed);
         this.frame = next;
      }
      if (this.lastPrepare != Long.MIN_VALUE && next.now <= this.lastPrepare) return this.rotateVector;
      double seconds = this.lastPrepare == Long.MIN_VALUE ? 0.0 : Math.clamp((next.now - this.lastPrepare) / 1.0E9, 0.0, .05);
      this.frame = next;
      this.lastPrepare = next.now;
      this.updateHistory(next);
      boolean wasContact = this.contact.holding();
      if (this.contact.update(next.box, next.eye, next.contact, next.now)) {
         this.rotateVector = ContactAim.forward(next.eye, next.yaw, next.pitch);
         this.targetYaw = next.yaw; this.targetPitch = next.pitch;
         this.yawVelocity = this.pitchVelocity = this.yawAcceleration = this.pitchAcceleration = 0.0F;
         this.prediction = Vec3.ZERO;
         this.stableMillis = 0.0;
         this.attackAllowed = false;
         this.prepared = true;
         return this.rotateVector;
      }
      if (wasContact) {
         this.lastSwitchTime = Long.MIN_VALUE;
         this.microYaw = this.microPitch = this.overshootYaw = this.overshootPitch = 0.0;
         this.overshootStarted = Long.MIN_VALUE;
      }
      Vec3 relative = this.estimatedVelocity.subtract(next.playerVelocity);
      Vec3 away = next.box.getCenter().subtract(next.eye).normalize();
      this.radialVelocity = relative.dot(away);
      this.updateFocus(seconds, false);
      Vec3 currentHit = AimGeometry.hit(next.eye, next.yaw, next.pitch, AimGeometry.inset(next.box), next.range);
      boolean inside = currentHit != null && next.visible.test(currentHit);
      this.attentionStability += ((inside && !this.reversal ? 1.0 : 0.0) - this.attentionStability)
         * AimGeometry.response(seconds, .16);
      this.currentHoldTime += (this.holdTimeTarget - this.currentHoldTime) * AimGeometry.response(seconds, .07);
      DroidMultipoint.Point point = this.multipoint.current();
      boolean pointVisible = point != null && next.visible.test(AimGeometry.world(point.local, next.box));
      boolean beforeHit = next.attackReady && inside;
      boolean expired = this.lastSwitchTime == Long.MIN_VALUE || next.now - Math.max(this.lastSwitchTime, this.lastSelectionAttempt)
         >= this.currentHoldTime * 1_000_000.0;
      double attackHold = Math.min(MAX_HOLD_MS, this.holdTimeTarget + 18.0 + this.attentionStability * 7.0);
      if (point == null || !pointVisible || expired && (!beforeHit || millis(next.now, this.lastSwitchTime) >= attackHold)) {
         this.lastSelectionAttempt = next.now;
         DroidMultipoint.Point selected = this.multipoint.select(new DroidMultipoint.Context(next.now, next.box, next.eye,
            next.yaw, next.pitch, next.range, relative, next.attackReady, this.desiredFocusDistance, next.visible));
         if (selected == null) { this.rotateVector = null; this.attackAllowed = this.prepared = false; return null; }
         if (selected != point) {
            this.switches++;
            this.lastSwitchTime = next.now;
            this.newAttentionGoal(selected, inside);
            this.updateFocus(0.0, true);
         }
         point = selected;
      }
      Vec3 intended = AimGeometry.world(point.local, next.box);
      double heading = Math.clamp(this.movementConsistency, 0.0, 1.0);
      double horizon = Math.clamp(.018 + heading * .055 + this.desiredFocusDistance * .008, 0.0, MAX_PREDICTION_SECONDS);
       if (this.reversal) horizon *= .12;
       Vec3 velocity = this.estimatedVelocity;
      Vec3 desiredPrediction = velocity.subtract(next.playerVelocity.scale(.65)).scale(horizon)
         .add(this.targetAcceleration.scale(.5 * horizon * horizon * heading));
      double maximum = Math.min(MAX_PREDICTION_BLOCKS, Math.min(next.box.getXsize(), next.box.getZsize()) * .32);
      desiredPrediction = limit(desiredPrediction, maximum);
      this.prediction = this.prediction.lerp(desiredPrediction, AimGeometry.response(seconds, this.reversal ? .10 : .065));
      this.rotateVector = AimGeometry.clamp(intended.add(this.prediction), AimGeometry.inset(next.box));
      if (this.rotateVector.distanceToSqr(next.eye) > next.range * next.range || !next.visible.test(this.rotateVector)) {
         this.rotateVector = intended;
      }
      this.updateMicro(seconds);
       float[] desired = AimGeometry.angles(next.eye, this.rotateVector, next.yaw, next.pitch);
      double envelope = this.overshootStarted == Long.MIN_VALUE ? 0.0
         : Math.sin(Math.PI * Math.clamp(millis(next.now, this.overshootStarted) / 160.0, 0.0, 1.0));
      this.targetYaw = desired[0] + (float)(this.microYaw + this.overshootYaw * envelope);
      this.targetPitch = Mth.clamp(desired[1] + (float)(this.microPitch + this.overshootPitch * envelope), -90.0F, 90.0F);
      this.aimError = AimGeometry.error(next.yaw, next.pitch, this.targetYaw, this.targetPitch);
      Vec3 safe = this.safetyPoint(next.yaw, next.pitch);
       float[] safeAngles = AimGeometry.angles(next.eye, safe, next.yaw, next.pitch);
      this.boundaryError = inside ? 0.0 : AimGeometry.error(next.yaw, next.pitch, safeAngles[0], safeAngles[1]);
      this.selectPhase(inside);
      double distance = next.eye.distanceTo(next.box.getCenter());
      double pressure = Math.clamp((distance - (next.range - this.desiredFocusDistance)) / Math.max(.1, this.desiredFocusDistance), 0.0, 1.0);
      this.targetSpeed = (float)(inside ? 30.5 + Math.min(2.0, this.aimError * .10 + relative.length() * .16)
         : this.boundaryError < 3.0 ? 33.5 : this.boundaryError < 12.0 ? 35.7 : 38.0);
      if (this.phase == Phase.CORRECTING) this.targetSpeed = Math.max(this.targetSpeed, (float)(36.0 + pressure * 2.0));
      float changeRate = this.targetSpeed > this.speed ? 90.0F : 29.0F;
      this.speed = approach(this.speed, Math.clamp(this.targetSpeed, MIN_ATTACK_SPEED, MAX_ATTACK_SPEED), (float)(seconds * changeRate));
      float desiredSmoothing = this.phase == Phase.CORRECTING ? 1.0F : next.attackReady ? .94F : .80F;
      this.smoothFactor += (desiredSmoothing - this.smoothFactor) * (float)AimGeometry.response(seconds, .095);
      this.prepared = true;
      return this.rotateVector;
   }

   private void updateHistory(Frame next) {
      if (this.lastSampleTime != Long.MIN_VALUE && this.lastSampleTick == next.tick) return;
      Position previous = this.positions.peekLast();
      if (previous != null && next.position.distanceToSqr(previous.point) > 16.0) {
          this.positions.clear(); this.estimatedVelocity = Vec3.ZERO;
         this.prediction = this.targetAcceleration = Vec3.ZERO;
         this.yawVelocity = this.pitchVelocity = 0.0F;
         this.stableMillis = 0.0; this.attackAllowed = false;
         previous = null;
      }
      this.lastSampleTick = next.tick;
      this.lastSampleTime = next.now;
      this.positions.addLast(new Position(next.position, next.now, next.tick));
      while (this.positions.size() > POSITION_HISTORY) this.positions.removeFirst();
      if (previous == null) {
         this.estimatedVelocity = limit(next.targetVelocity, 20.0);
         return;
      }
      double seconds = Math.clamp((next.now - previous.time) / 1.0E9, .005, .25);
      Vec3 raw = limit(next.position.subtract(previous.point).scale(1.0 / seconds), 20.0);
      Vec3 direction = raw.normalize();
      double alignment = raw.lengthSqr() < .04 || this.previousDirection.lengthSqr() < .01 ? 1.0 : direction.dot(this.previousDirection);
      this.reversal = alignment < .15 && raw.lengthSqr() > .16 && this.estimatedVelocity.lengthSqr() > .09;
       if (this.reversal) this.movementConsistency *= .3;
      this.movementConsistency += ((alignment + 1.0) * .5 - this.movementConsistency) * AimGeometry.response(seconds, .24);
      // Use several past positions to reject jitter; favor the latest segment after a direction change.
      Position first = this.positions.peekFirst();
      double span = Math.max(.005, (next.now - first.time) / 1.0E9);
      Vec3 historyVelocity = next.position.subtract(first.point).scale(1.0 / span);
      Vec3 observed = raw.lerp(historyVelocity, this.reversal ? .06 : .30);
      Vec3 old = this.estimatedVelocity;
      this.estimatedVelocity = old.lerp(observed, AimGeometry.response(seconds, this.reversal ? .045 : .075));
      this.targetAcceleration = limit(this.estimatedVelocity.subtract(old).scale(1.0 / seconds), 35.0);
      if (raw.lengthSqr() > .04) this.previousDirection = direction;
   }

   private void newAttentionGoal(DroidMultipoint.Point point, boolean inside) {
      double speed = this.estimatedVelocity.subtract(this.frame.playerVelocity).length();
      double goal = 125.0 - Math.min(75.0, speed * 14.0) + this.attentionStability * 14.0;
      if (this.phase == Phase.CORRECTING || point.previousDistance > .57) goal = Math.min(goal, 48.0);
      if (millis(this.frame.now, this.lastAttack) < 120.0) goal = Math.min(goal, 72.0);
      if (this.frame.attackReady && inside) goal = Math.max(goal, 105.0);
      goal += this.random.nextDouble(-14.0, 14.0);
      if (!this.recentHoldHistory.isEmpty()) {
         double average = this.recentHoldHistory.stream().mapToDouble(Double::doubleValue).average().orElse(85.0);
         goal += Math.clamp(goal - average, -8.0, 8.0) * .25;
      }
      this.holdTimeTarget = Math.clamp(goal, MIN_HOLD_MS, MAX_HOLD_MS);
      this.recentHoldHistory.addLast(this.holdTimeTarget);
      while (this.recentHoldHistory.size() > 8) this.recentHoldHistory.removeFirst();
      this.microYawTarget = this.random.nextDouble(-.13, .13);
      this.microPitchTarget = this.random.nextDouble(-.065, .065);
      this.overshootYaw = this.overshootPitch = 0.0;
      if (!this.frame.attackReady && point.previousDistance > .25 && this.aimError > 6.0 && this.random.nextDouble() < .055) {
         this.overshootYaw = this.random.nextDouble(-.32, .32);
         this.overshootPitch = this.random.nextDouble(-.12, .12);
         this.overshootStarted = this.frame.now;
      }
   }

   private void updateMicro(double seconds) {
      this.microYawVelocity += ((this.microYawTarget - this.microYaw) * 8.0 - this.microYawVelocity) * AimGeometry.response(seconds, .08);
      this.microPitchVelocity += ((this.microPitchTarget - this.microPitch) * 6.0 - this.microPitchVelocity) * AimGeometry.response(seconds, .11);
      this.microYaw = Math.clamp(this.microYaw + Math.clamp(this.microYawVelocity, -.65, .65) * seconds, -.16, .16);
      this.microPitch = Math.clamp(this.microPitch + Math.clamp(this.microPitchVelocity, -.32, .32) * seconds, -.08, .08);
   }

   private void updateFocus(double seconds, boolean decision) {
      boolean changedMotion = Math.abs(this.radialVelocity - this.previousRadialVelocity) > 1.2;
      if ((decision || changedMotion) && millis(this.frame.now, this.lastFocusChange) >= 180.0) {
         double desired = .45 + Math.max(0.0, this.radialVelocity) * .09
            + this.estimatedVelocity.subtract(this.frame.playerVelocity).length() * .035;
         desired += this.random.nextDouble(-.065, .065);
         double limit = Math.abs(this.radialVelocity) > 2.0 && this.random.nextDouble() < .07 ? .55 : .16;
         this.focusTarget += Math.clamp(desired - this.focusTarget, -limit, limit);
         this.focusTarget = Math.clamp(this.focusTarget, MIN_FOCUS, MAX_FOCUS);
         this.lastFocusChange = this.frame.now;
         this.previousRadialVelocity = this.radialVelocity;
      }
      this.desiredFocusDistance += Math.clamp((this.focusTarget - this.desiredFocusDistance)
         * AimGeometry.response(seconds, .30), -seconds * .8, seconds * .8);
   }

   private void selectPhase(boolean inside) {
      boolean correcting = !inside && (this.boundaryError > .6 || this.reversal) || inside && this.boundaryError > 1.0;
       if (correcting) {
         if (this.phase != Phase.CORRECTING) this.lastLargeCorrection = this.frame.now;
         this.phase = Phase.CORRECTING;
      } else if (inside && this.phase == Phase.CORRECTING) {
         this.phase = Phase.RECOVERING;
      } else if (this.phase == Phase.RECOVERING && this.speed > 33.0F) {
         // Recovery ends when velocity and the adaptive cap have settled, rather than at a fixed timeout.
      } else if (this.frame.attackReady && inside && this.stableMillis >= 22.0) {
         this.phase = Phase.ATTACKING;
       } else if (inside) {
         this.phase = Phase.STABILIZING;
      } else {
         this.phase = Phase.TRACKING;
      }
   }

   /** Called only by RotationHandler; uses its existing MouseQuantizer for the final GCD stage. */
   public Output rotate(float yaw, float pitch, float tickDelta, MouseQuantizer quantizer, float gcd) {
      return this.rotate(yaw, pitch, tickDelta, quantizer, gcd, 52.0F, 44.0F);
   }

   public Output rotate(float yaw, float pitch, float tickDelta, MouseQuantizer quantizer, float gcd,
                         float baseYawSpeed, float basePitchSpeed) {
      if (!this.prepared || this.frame == null || !Float.isFinite(yaw) || !Float.isFinite(pitch) || Math.abs(pitch) > 90.0F) {
         this.attackAllowed = false;
         return new Output(Float.isFinite(yaw) ? yaw : 0.0F, Float.isFinite(pitch) ? Mth.clamp(pitch, -90.0F, 90.0F) : 0.0F,
            0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, false, false);
      }
      float ticks = Float.isFinite(tickDelta) ? Math.clamp(tickDelta, 0.0F, 1.0F) : 0.0F;
      float mouseStep = Float.isFinite(gcd) ? Math.clamp(gcd, .0001F, 2.0F) : .15F;
      if (this.contact.holding()) {
         quantizer.reset();
         this.attackAllowed = this.finalHit = false;
         return new Output(yaw, pitch, yaw, pitch, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, false, false);
      }
      boolean urgent = this.phase == Phase.CORRECTING || this.frame.attackReady;
      float maxChange = urgent ? MAX_ATTACK_SPEED : TRACKING_MAX_CHANGE;
      float yawLimit = Math.min(Math.min(maxChange, this.speed), Math.max(0.0F, baseYawSpeed) * this.smoothFactor);
      float pitchLimit = Math.min(Math.min(maxChange, this.speed * .79F), Math.max(0.0F, basePitchSpeed) * this.smoothFactor);
      float motorYaw = yaw, motorPitch = Mth.clamp(pitch, -90.0F, 90.0F);
      float oldYawVelocity = this.yawVelocity, oldPitchVelocity = this.pitchVelocity;
      float remaining = ticks;
      while (remaining > 1.0E-6F) {
         float dt = Math.min(.16F, remaining);
         float desiredYaw = this.targetYaw, desiredPitch = this.targetPitch;
         if (this.phase == Phase.CORRECTING) {
             float[] safe = AimGeometry.angles(this.frame.eye, this.safetyPoint(motorYaw, motorPitch), motorYaw, motorPitch);
            desiredYaw = safe[0] + Mth.wrapDegrees(desiredYaw - safe[0]) * .20F;
            desiredPitch = safe[1] + (desiredPitch - safe[1]) * .20F;
         }
         float yawDelta = Mth.wrapDegrees(desiredYaw - motorYaw);
         float pitchDelta = desiredPitch - motorPitch;
          float gain = (urgent ? 1.02F : .78F) * this.smoothFactor;
          this.targetYawVelocity = Math.clamp(yawDelta * gain, -yawLimit, yawLimit);
          this.targetPitchVelocity = Math.clamp(pitchDelta * gain * .79F, -pitchLimit, pitchLimit);
         float acceleration = this.phase == Phase.CORRECTING ? 34.0F : this.frame.attackReady ? 24.0F : 16.0F;
         boolean yawBraking = this.yawVelocity * this.targetYawVelocity < 0.0F || Math.abs(this.targetYawVelocity) < Math.abs(this.yawVelocity);
         boolean pitchBraking = this.pitchVelocity * this.targetPitchVelocity < 0.0F || Math.abs(this.targetPitchVelocity) < Math.abs(this.pitchVelocity);
         this.yawVelocity = approach(this.yawVelocity, this.targetYawVelocity, acceleration * (yawBraking ? 1.18F : 1.0F) * dt);
         this.pitchVelocity = approach(this.pitchVelocity, this.targetPitchVelocity, acceleration * .73F * (pitchBraking ? 1.12F : 1.0F) * dt);
         // Compensate the raw budget for smoothing so 30-38 is the effective cap, not an unused base speed.
         float rawYawLimit = yawLimit / this.smoothFactor;
         float rawPitchLimit = pitchLimit / this.smoothFactor;
         float yawStep = Math.clamp(this.yawVelocity * dt / this.smoothFactor, -rawYawLimit * dt, rawYawLimit * dt) * this.smoothFactor;
         float pitchStep = Math.clamp(this.pitchVelocity * dt / this.smoothFactor, -rawPitchLimit * dt, rawPitchLimit * dt) * this.smoothFactor;
         motorYaw += Math.clamp(yawStep, -maxChange * dt, maxChange * dt);
         motorPitch = Mth.clamp(motorPitch + Math.clamp(pitchStep, -maxChange * dt, maxChange * dt), -90.0F, 90.0F);
         remaining -= dt;
      }
      this.yawAcceleration = ticks > 0.0F ? (this.yawVelocity - oldYawVelocity) / ticks : 0.0F;
      this.pitchAcceleration = ticks > 0.0F ? (this.pitchVelocity - oldPitchVelocity) / ticks : 0.0F;
      // A safe current ray must not be pushed out by inertia or an overshoot.
      if (this.safeRay(yaw, pitch) && !this.safeRay(motorYaw, motorPitch)) {
         float low = 0.0F, high = 1.0F;
         for (int i = 0; i < 10; i++) {
            float mix = (low + high) * .5F;
            if (this.safeRay(Mth.lerp(mix, yaw, motorYaw), Mth.lerp(mix, pitch, motorPitch))) low = mix;
            else high = mix;
         }
         motorYaw = Mth.lerp(low * .90F, yaw, motorYaw);
         motorPitch = Mth.lerp(low * .90F, pitch, motorPitch);
      }
      float[] quantized = quantizer.movePolicy(yaw, pitch, this.targetYaw, this.targetPitch,
         motorYaw, motorPitch, mouseStep, yawLimit * ticks, pitchLimit * ticks);
      // The shared quantizer carries a fractional budget. Droid also requires a hard final cap.
      int yawCounts = Math.max(0, (int)Math.floor(yawLimit * ticks / mouseStep + 1.0E-5));
      int pitchCounts = Math.max(0, (int)Math.floor(pitchLimit * ticks / mouseStep + 1.0E-5));
      float finalYaw = yaw + Math.clamp(Math.round((quantized[0] - yaw) / mouseStep), -yawCounts, yawCounts) * mouseStep;
      float finalPitch = pitch + Math.clamp(Math.round((quantized[1] - pitch) / mouseStep), -pitchCounts, pitchCounts) * mouseStep;
      if (Math.abs(finalYaw - quantized[0]) > 1.0E-5F || Math.abs(finalPitch - quantized[1]) > 1.0E-5F) quantizer.reset();
      // Validate AFTER GCD. Only neighboring mouse counts within the speed budget may be used.
      if (this.safeRay(motorYaw, motorPitch) && !this.safeRay(finalYaw, finalPitch)) {
         double best = Double.POSITIVE_INFINITY;
         float bestYaw = finalYaw, bestPitch = finalPitch;
         for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
               float candidateYaw = finalYaw + x * mouseStep, candidatePitch = finalPitch + y * mouseStep;
               if (candidatePitch < -90.0F || candidatePitch > 90.0F
                  || Math.abs(candidateYaw - yaw) > yawLimit * ticks + 1.0E-5F
                  || Math.abs(candidatePitch - pitch) > pitchLimit * ticks + 1.0E-5F
                  || !this.safeRay(candidateYaw, candidatePitch)) continue;
               double cost = AimGeometry.error(candidateYaw, candidatePitch, motorYaw, motorPitch);
               if (cost < best) { best = cost; bestYaw = candidateYaw; bestPitch = candidatePitch; }
            }
         }
         if (!Double.isFinite(best) && this.safeRay(yaw, pitch)) { bestYaw = yaw; bestPitch = pitch; }
         if (bestYaw != finalYaw || bestPitch != finalPitch) quantizer.reset();
         finalYaw = bestYaw; finalPitch = bestPitch;
      }
      if (!Float.isFinite(finalYaw) || !Float.isFinite(finalPitch)) {
         finalYaw = yaw; finalPitch = pitch; quantizer.reset(); this.prepared = false;
      }
      this.finalHit = this.safeRay(finalYaw, finalPitch);
       if (this.finalHit) this.stableMillis += ticks * 50.0;
      else this.stableMillis = 0.0;
       this.attackAllowed = this.finalHit && this.stableMillis >= 22.0
         && !this.contact.blocked(this.frame.now)
         && Math.abs(this.yawVelocity) <= yawLimit * .86F && Math.abs(this.pitchVelocity) <= pitchLimit * .86F;
      return new Output(finalYaw, finalPitch, this.targetYaw, this.targetPitch, maxChange, this.smoothFactor,
         yawLimit, pitchLimit, finalYaw - yaw, finalPitch - pitch, this.finalHit, this.attackAllowed);
   }

   private Vec3 safetyPoint(float yaw, float pitch) {
      AABB safeBox = AimGeometry.inset(this.frame.box);
      double distance = this.frame.eye.distanceTo(safeBox.getCenter());
      Vec3 projected = this.frame.eye.add(Vec3.directionFromRotation(pitch, yaw).scale(distance));
      Vec3 safe = AimGeometry.clamp(projected, safeBox);
      if (!this.frame.visible.test(safe) && this.rotateVector != null) safe = this.rotateVector;
      return safe;
   }

   private boolean safeRay(float yaw, float pitch) {
      Vec3 hit = AimGeometry.hit(this.frame.eye, yaw, pitch, AimGeometry.inset(this.frame.box), this.frame.range);
      return hit != null && this.frame.visible.test(hit);
   }

   public boolean allowsAttack(Object target, long now, Vec3 eye, AABB box, double range, float yaw, float pitch,
                                Predicate<Vec3> visible) {
      if (!this.prepared || !this.attackAllowed || this.contact.blocked(now) || this.target != target || now - this.lastPrepare < 0L
          || now - this.lastPrepare > 100_000_000L || box.contains(eye) || !Float.isFinite(yaw) || !Float.isFinite(pitch)) return false;
      Vec3 actualHit = AimGeometry.hit(eye, yaw, pitch, AimGeometry.inset(box), range);
      // A hit anywhere within the safe box is acceptable; the chosen Multipoint is not an attack prerequisite.
      return actualHit != null && visible.test(actualHit);
   }

   public void attacked(long now) {
      this.lastAttack = now;
      this.phase = Phase.RECOVERING;
      this.stableMillis = 0.0;
      this.attackAllowed = false;
   }

   public void reset() {
      this.frame = null; this.target = null; this.rotateVector = null;
      this.multipoint.clear();
      this.contact.reset();
      this.positions.clear(); this.recentHoldHistory.clear();
       this.lastPrepare = this.lastSampleTime = this.lastSwitchTime = Long.MIN_VALUE;
      this.lastSelectionAttempt = Long.MIN_VALUE;
       this.lastLargeCorrection = this.lastAttack = this.lastFocusChange = Long.MIN_VALUE;
      this.lastSampleTick = this.switches = 0;
       this.estimatedVelocity = this.previousDirection = this.prediction = this.targetAcceleration = Vec3.ZERO;
      this.currentHoldTime = this.holdTimeTarget = 85.0;
       this.attentionStability = this.stableMillis = this.aimError = this.boundaryError = 0.0;
      this.desiredFocusDistance = this.focusTarget = .5; this.movementConsistency = .5;
      this.radialVelocity = this.previousRadialVelocity = 0.0;
      this.targetYaw = this.targetPitch = this.yawVelocity = this.pitchVelocity = this.targetYawVelocity = this.targetPitchVelocity = 0.0F;
      this.yawAcceleration = this.pitchAcceleration = 0.0F;
      this.speed = this.targetSpeed = 31.5F; this.smoothFactor = .88F;
      this.microYaw = this.microPitch = this.microYawTarget = this.microPitchTarget = this.microYawVelocity = this.microPitchVelocity = 0.0;
      this.overshootYaw = this.overshootPitch = 0.0; this.overshootStarted = Long.MIN_VALUE;
      this.finalHit = this.attackAllowed = this.reversal = this.prepared = false;
      this.phase = Phase.TRACKING;
   }

   public Snapshot snapshot() {
      return new Snapshot(this.phase, this.aimError, this.boundaryError, this.currentHoldTime, this.holdTimeTarget,
          this.attentionStability, 0.0, this.desiredFocusDistance, this.estimatedVelocity, this.prediction,
         this.positions.size(), this.switches, this.speed, this.targetSpeed, this.yawVelocity, this.pitchVelocity,
         this.yawAcceleration, this.pitchAcceleration, this.stableMillis, this.lastLargeCorrection, this.finalHit, this.attackAllowed);
   }

   public DroidMultipoint multipoint() { return this.multipoint; }
   public Vec3 rotateVector() { return this.rotateVector; }
   public float targetYaw() { return this.targetYaw; }
   public float targetPitch() { return this.targetPitch; }
   public List<Double> recentHolds() { return List.copyOf(this.recentHoldHistory); }
   public float yawVelocity() { return this.yawVelocity; }
   public float pitchVelocity() { return this.pitchVelocity; }

   private static Vec3 limit(Vec3 vector, double maximum) {
      double length = vector.length();
      return length > maximum ? vector.scale(maximum / length) : vector;
   }

   private static double millis(long now, long then) { return then == Long.MIN_VALUE ? Double.POSITIVE_INFINITY : (now - then) / 1.0E6; }
   private static float approach(float value, float goal, float amount) { return value + Math.clamp(goal - value, -amount, amount); }
}
