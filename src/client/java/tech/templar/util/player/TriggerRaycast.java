package tech.templar.util.player;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;

/** Exact crosshair intersections; broad-phase search bounds must never enlarge an attack hitbox. */
public final class TriggerRaycast {
   private TriggerRaycast() { }

   public static double rangeBlocks(boolean custom, double configuredBlocks, double weaponBlocks) {
      double blocks = custom ? configuredBlocks : weaponBlocks;
      if (!Double.isFinite(blocks)) return 3.0;
      return custom ? Math.clamp(blocks, 1.0, 6.0) : Math.max(0.0, blocks);
   }

   public record Ray(Vec3 origin, Vec3 end) {
      public static Ray aimed(Vec3 origin, Vec3 direction, double blocks) {
         return new Ray(origin, origin.add(direction.normalize().scale(blocks)));
      }

      /** Unproject the screen center through the actual view, including view bob and hurt-camera transforms. */
      public static Ray screenCenter(Vec3 cameraPosition, Matrix4fc modelView, Matrix4fc projection,
                                     Vec3 playerEye, double blocks) {
         if (modelView == null || projection == null) return null;
         Matrix4f inverse = new Matrix4f(projection).mul(modelView).invert();
         Vector4f near = inverse.transform(new Vector4f(0.0F, 0.0F, 1.0F, 1.0F));
         // An intermediate depth also works with an infinite far plane on either graphics depth convention.
         Vector4f far = inverse.transform(new Vector4f(0.0F, 0.0F, 0.5F, 1.0F));
         if (near.w == 0.0F || far.w == 0.0F) return null;
         near.div(near.w);
         far.div(far.w);
         Vec3 origin = cameraPosition.add(near.x, near.y, near.z);
         Vec3 direction = new Vec3(far.x - near.x, far.y - near.y, far.z - near.z);
         if (!Double.isFinite(origin.lengthSqr()) || !Double.isFinite(direction.lengthSqr()) || direction.lengthSqr() == 0.0) return null;
         return aimed(origin, direction, blocks + origin.distanceTo(playerEye));
      }

      public AABB searchBounds() { return new AABB(this.origin, this.end); }
   }

   public record Candidate<T>(T entity, AABB bounds, AABB renderedBounds, boolean pickFromInside) { }
   public record Hit<T>(T entity, Vec3 location) { }

   public static <T> Hit<T> pick(Ray playerRay, Ray cameraRay, Iterable<Candidate<T>> candidates,
                                double playerWallDistanceSquared, double cameraWallDistanceSquared) {
      Hit<T> playerHit = nearest(playerRay, candidates, false, playerWallDistanceSquared);
      if (playerHit == null) return null;
      Hit<T> cameraHit = nearest(cameraRay, candidates, true, cameraWallDistanceSquared);
      return cameraHit != null && playerHit.entity() == cameraHit.entity() ? playerHit : null;
   }

   public static <T> Hit<T> pick(Ray playerRay, Ray cameraRay, Ray sentRay, Iterable<Candidate<T>> candidates,
                                double playerWallDistanceSquared, double cameraWallDistanceSquared, double sentWallDistanceSquared) {
      if (sentRay == null) return null;
      Hit<T> currentHit = pick(playerRay, cameraRay, candidates, playerWallDistanceSquared, cameraWallDistanceSquared);
      if (currentHit == null) return null;
      Hit<T> sentHit = nearest(sentRay, candidates, false, sentWallDistanceSquared);
      return sentHit != null && sentHit.entity() == currentHit.entity() ? currentHit : null;
   }

   /** Silent aim checks the current and last queued combat rays independently of the free camera. */
   public static <T> Hit<T> pickAim(Ray currentRay, Ray sentRay, Iterable<Candidate<T>> candidates,
                                    double currentWallDistanceSquared, double sentWallDistanceSquared) {
      if (currentRay == null || sentRay == null) return null;
      Hit<T> current = nearest(currentRay, candidates, false, currentWallDistanceSquared);
      Hit<T> sent = nearest(sentRay, candidates, false, sentWallDistanceSquared);
      return current != null && sent != null && current.entity() == sent.entity() ? current : null;
   }

   private static <T> Hit<T> nearest(Ray ray, Iterable<Candidate<T>> candidates, boolean rendered, double wallDistanceSquared) {
      if (ray.origin().distanceToSqr(ray.end()) <= 0.0) return null;
      Hit<T> result = null;
      double nearest = Double.POSITIVE_INFINITY;
      for (Candidate<T> candidate : candidates) {
         AABB box = rendered ? candidate.renderedBounds() : candidate.bounds();
         Vec3 location;
         if (box.contains(ray.origin())) {
            if (!candidate.pickFromInside()) continue;
            location = ray.origin();
         } else {
            location = intersection(box, ray);
            if (location == null) continue;
         }
         double squared = ray.origin().distanceToSqr(location);
         if (squared < nearest && squared < wallDistanceSquared) {
            nearest = squared;
            result = new Hit<>(candidate.entity(), location);
         }
      }
      return result;
   }

   /** Closed segment/slab intersection includes the selected range endpoint without adding an aim margin. */
   private static Vec3 intersection(AABB box, Ray ray) {
      double entry = 0.0, exit = 1.0;
      for (int axis = 0; axis < 3; axis++) {
         double from = axis == 0 ? ray.origin().x : axis == 1 ? ray.origin().y : ray.origin().z;
         double to = axis == 0 ? ray.end().x : axis == 1 ? ray.end().y : ray.end().z;
         double min = axis == 0 ? box.minX : axis == 1 ? box.minY : box.minZ;
         double max = axis == 0 ? box.maxX : axis == 1 ? box.maxY : box.maxZ;
         double delta = to - from;
         if (delta == 0.0) {
            if (from < min || from > max) return null;
         } else {
            double first = (min - from) / delta, last = (max - from) / delta;
            entry = Math.max(entry, Math.min(first, last));
            exit = Math.min(exit, Math.max(first, last));
            if (entry > exit) return null;
         }
      }
      return ray.origin().lerp(ray.end(), entry);
   }
}
