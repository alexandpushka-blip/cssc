package tech.templar.world;

import java.util.function.Predicate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Stateful aim policies executed by the shared rotation owner and mouse quantizer. */
public interface AimRotationController {
   final class Frame {
      public final Object target;
      public final long seed, now;
      public final int tick;
      public final AABB box;
      public final Vec3 position, targetVelocity, playerVelocity, eye;
      public final float yaw, pitch;
      public final double range;
      public final boolean attackReady, contact;
      public final Predicate<Vec3> visible;

      public Frame(Object target, long seed, long now, int tick, AABB box, Vec3 position,
                   Vec3 targetVelocity, Vec3 playerVelocity, Vec3 eye, float yaw, float pitch,
                   double range, boolean attackReady, Predicate<Vec3> visible, boolean contact) {
         this.target = target; this.seed = seed; this.now = now; this.tick = tick; this.box = box;
         this.position = position; this.targetVelocity = targetVelocity; this.playerVelocity = playerVelocity;
         this.eye = eye; this.yaw = yaw; this.pitch = pitch; this.range = range;
         this.attackReady = attackReady; this.visible = visible; this.contact = contact;
      }
      public Frame(Object target, long seed, long now, int tick, AABB box, Vec3 position,
                   Vec3 targetVelocity, Vec3 playerVelocity, Vec3 eye, float yaw, float pitch,
                   double range, boolean attackReady, Predicate<Vec3> visible) {
         this(target, seed, now, tick, box, position, targetVelocity, playerVelocity, eye, yaw, pitch,
            range, attackReady, visible, false);
      }
   }

   record Output(float yaw, float pitch, float targetYaw, float targetPitch, float maxChange,
                 float smoothFactor, float effectiveYawLimit, float effectivePitchLimit,
                 float yawDelta, float pitchDelta, boolean insideHitbox, boolean attackAllowed) { }

   Vec3 prepare(Frame frame);
   Output rotate(float yaw, float pitch, float tickDelta, MouseQuantizer quantizer, float gcd,
                 float baseYawSpeed, float basePitchSpeed);
   boolean allowsAttack(Object target, long now, Vec3 eye, AABB box, double range, float yaw, float pitch,
                        Predicate<Vec3> visible);
   void attacked(long now);
   void reset();
   float yawVelocity();
   float pitchVelocity();

   static boolean valid(Frame frame) {
      return frame != null && frame.target != null && frame.box != null && frame.visible != null
         && AimGeometry.finite(frame.position) && AimGeometry.finite(frame.eye)
         && AimGeometry.finite(frame.targetVelocity) && AimGeometry.finite(frame.playerVelocity)
         && Float.isFinite(frame.yaw) && Float.isFinite(frame.pitch) && Math.abs(frame.pitch) <= 90.0F
         && Double.isFinite(frame.range) && frame.range > 0.0
         && AimGeometry.finite(new Vec3(frame.box.minX, frame.box.minY, frame.box.minZ))
         && AimGeometry.finite(new Vec3(frame.box.maxX, frame.box.maxY, frame.box.maxZ))
         && frame.box.getXsize() > 0.0 && frame.box.getYsize() > 0.0 && frame.box.getZsize() > 0.0;
   }
}
