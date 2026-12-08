package tech.templar.world;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Contact has no meaningful point-bearing: retain the current look and reacquire after separation. */
public final class ContactAim {
   public static final long SETTLE_NANOS = 120_000_000L;
   private boolean holding;
   private long separatedAt = Long.MIN_VALUE;

   public boolean update(AABB box, Vec3 eye, boolean bodiesOverlap, long now) {
      Vec3 nearest = AimGeometry.clamp(eye, box);
      double margin = this.holding ? .14 : .06;
      boolean close = bodiesOverlap || eye.distanceToSqr(nearest) <= margin * margin;
      if (this.holding && !close) this.separatedAt = now;
      this.holding = close;
      return close;
   }

   public boolean blocked(long now) {
      return this.holding || this.separatedAt != Long.MIN_VALUE
         && (now < this.separatedAt || now - this.separatedAt < SETTLE_NANOS);
   }

   public boolean holding() { return this.holding; }
   public void reset() { this.holding = false; this.separatedAt = Long.MIN_VALUE; }

   public static boolean overlaps(AABB player, AABB target) {
      return player.deflate(.015).intersects(target);
   }

   public static Vec3 forward(Vec3 eye, float yaw, float pitch) {
      return eye.add(Vec3.directionFromRotation(pitch, yaw).scale(.5));
   }
}
