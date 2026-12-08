package tech.templar.world;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Geometry shared by aim intent, motor safety, and the final attack gate. */
public final class AimGeometry {
   private AimGeometry() { }

   public static float[] angles(Vec3 eye, Vec3 point) {
      Vec3 delta = point.subtract(eye);
      return new float[]{(float)Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0F,
         (float)-Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z)))};
   }

   public static float[] angles(Vec3 eye, Vec3 point, float fallbackYaw, float fallbackPitch) {
      Vec3 delta = point.subtract(eye);
      if (delta.lengthSqr() < 1.0E-12) return new float[]{fallbackYaw, fallbackPitch};
      float[] result = angles(eye, point);
      if (delta.horizontalDistanceSqr() < 1.0E-8) result[0] = fallbackYaw;
      return result;
   }

   public static double error(float yaw, float pitch, float targetYaw, float targetPitch) {
      return Math.hypot(Mth.wrapDegrees(targetYaw - yaw), targetPitch - pitch);
   }

   public static Vec3 clamp(Vec3 point, AABB box) {
      return new Vec3(Mth.clamp(point.x, box.minX, box.maxX), Mth.clamp(point.y, box.minY, box.maxY),
         Mth.clamp(point.z, box.minZ, box.maxZ));
   }

   public static AABB inset(AABB box) {
      double x = Math.min(0.035, box.getXsize() * 0.08);
      double y = Math.min(0.035, box.getYsize() * 0.04);
      double z = Math.min(0.035, box.getZsize() * 0.08);
      return new AABB(box.minX + x, box.minY + y, box.minZ + z, box.maxX - x, box.maxY - y, box.maxZ - z);
   }

   public static Vec3 world(Vec3 local, AABB box) {
      return new Vec3(box.minX + box.getXsize() * local.x, box.minY + box.getYsize() * local.y,
         box.minZ + box.getZsize() * local.z);
   }

   /** Closed ray/box intersection, bounded by the real attack distance. */
   public static Vec3 hit(Vec3 eye, float yaw, float pitch, AABB box, double range) {
      if (!Float.isFinite(yaw) || !Float.isFinite(pitch) || Math.abs(pitch) > 90.0F
         || !finite(eye) || !Double.isFinite(range) || range <= 0.0) return null;
      Vec3 direction = Vec3.directionFromRotation(pitch, yaw);
      double entry = 0.0, exit = range;
      for (int axis = 0; axis < 3; axis++) {
         double origin = axis == 0 ? eye.x : axis == 1 ? eye.y : eye.z;
         double delta = axis == 0 ? direction.x : axis == 1 ? direction.y : direction.z;
         double low = axis == 0 ? box.minX : axis == 1 ? box.minY : box.minZ;
         double high = axis == 0 ? box.maxX : axis == 1 ? box.maxY : box.maxZ;
         if (Math.abs(delta) < 1.0E-12) {
            if (origin < low || origin > high) return null;
         } else {
            double first = (low - origin) / delta, last = (high - origin) / delta;
            entry = Math.max(entry, Math.min(first, last));
            exit = Math.min(exit, Math.max(first, last));
            if (entry > exit) return null;
         }
      }
      return eye.add(direction.scale(entry));
   }

   public static boolean finite(Vec3 point) {
      return point != null && Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
   }

   public static double response(double seconds, double timeConstant) {
      return -Math.expm1(-Math.max(0.0, seconds) / timeConstant);
   }
}
