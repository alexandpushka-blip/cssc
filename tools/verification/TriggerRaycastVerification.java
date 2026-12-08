import java.util.List;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import tech.templar.util.player.TriggerRaycast;
import tech.templar.util.player.TriggerRaycast.Candidate;
import tech.templar.util.player.TriggerRaycast.Hit;
import tech.templar.util.player.TriggerRaycast.Ray;
import tech.templar.util.player.TriggerTiming;

public final class TriggerRaycastVerification {
   private static final Vec3 EYE = new Vec3(0.0, 1.62, 0.0);
   private static final Vec3 FORWARD = new Vec3(0.0, 0.0, 1.0);
   private static final double CLEAR = Double.POSITIVE_INFINITY;
   private static final Object TARGET = new Object();
   private static int assertions;

   public static void main(String[] args) {
      verify();
      System.out.println("PASS: " + assertions + " exact crosshair/range checks; block units; unexpanded boxes; camera/player agreement; occlusion; moving targets; sprint-reset revalidation");
   }

   public static void verify() {
      verifyBlockRange();
      verifyExactAim();
      verifyCameraAndMotion();
      verifyScreenCenter();
      verifyOcclusion();
      verifyResetTargetLeavesAim();
   }

   private static void verifyBlockRange() {
      for (double blocks : new double[]{1.0, 2.9, 3.0, 3.1, 4.0, 6.0}) {
         double actual = TriggerRaycast.rangeBlocks(true, blocks, 3.0);
         require(actual == blocks, "Configured block distance is capped by the weapon or rescaled");
         Ray ray = Ray.aimed(EYE, FORWARD, actual);
         require(Math.abs(ray.origin().distanceTo(ray.end()) - blocks) < 1.0E-12, "Ray length differs from the configured block count");
         require(hit(ray, box(0.0, blocks - 0.0001)) != null, "A target just inside the selected range is missed");
         require(hit(ray, box(0.0, blocks)) != null, "An exact block-range boundary is missed");
         require(hit(ray, box(0.0, blocks + 0.0001)) == null, "A target outside the selected range is attacked");
      }
      require(TriggerRaycast.rangeBlocks(false, 6.0, 3.0) == 3.0, "Disabled custom range changes vanilla reach");
      require(TriggerRaycast.rangeBlocks(false, 1.0, 5.0) == 5.0, "Disabled custom range ignores weapon reach");
      require(TriggerRaycast.rangeBlocks(true, 0.0, 3.0) == 1.0, "Damaged saved range bypasses the minimum");
      require(TriggerRaycast.rangeBlocks(true, 100.0, 3.0) == 6.0, "Damaged saved range bypasses the maximum");
      require(TriggerRaycast.rangeBlocks(true, Double.NaN, 3.0) == 3.0, "NaN saved range does not use the default");
      require(hit(Ray.aimed(EYE, FORWARD.scale(100.0), 3.0), box(0.0, 3.01)) == null,
         "An unnormalized direction multiplies the block distance");
      AABB diagonal = new AABB(1.0, 1.2, 1.0, 1.5, 1.8, 1.5);
      Vec3 diagonalDirection = new Vec3(1.0, 0.0, 1.0);
      require(hit(Ray.aimed(EYE, diagonalDirection, Math.sqrt(2.0) + 1.0E-6), diagonal) != null,
         "Diagonal reach uses coordinate distance instead of blocks along the ray");
      require(hit(Ray.aimed(EYE, diagonalDirection, Math.sqrt(2.0) - 1.0E-6), diagonal) == null,
         "Diagonal reach exceeds its Euclidean block distance");
      Hit<Object> nearFace = hit(Ray.aimed(EYE, FORWARD, 3.0), box(0.0, 2.9));
      require(nearFace != null && Math.abs(nearFace.location().z - 2.9) < 1.0E-12,
         "Reach is measured to the entity center instead of the hitbox surface");
   }

   private static void verifyScreenCenter() {
      // GameRenderer uses a reversed-Z projection; depth 1 is near and depth 0 is farther away.
      float fov = (float)Math.toRadians(70.0), aspect = 16.0F / 9.0F;
      float scaleY = 1.0F / (float)Math.tan(fov / 2.0F);
      Matrix4f infinite = new Matrix4f().zero().m00(scaleY / aspect).m11(scaleY).m23(-1.0F).m32(0.05F);
      Matrix4f[] projections = new Matrix4f[]{
         new Matrix4f().setPerspective(fov, aspect, 1000.0F, 0.05F, false),
         new Matrix4f().setPerspective(fov, aspect, 1000.0F, 0.05F, true),
         infinite
      };
      for (Matrix4f projection : projections) {
         for (Matrix4f view : new Matrix4f[]{
            new Matrix4f(),
            new Matrix4f().rotateY(0.4F),
            new Matrix4f().rotateZ(0.12F).rotateX(0.08F).translate(0.04F, -0.03F, 0.02F),
            new Matrix4f().rotateY(-0.7F).rotateX(-0.2F).translate(-0.08F, 0.04F, 0.01F)
      }) {
            Ray screen = Ray.screenCenter(EYE, view, projection, EYE, 3.0);
            require(screen != null, "Valid camera matrices do not produce a crosshair ray");
            Vec3 middle = screen.origin().lerp(screen.end(), 0.5);
            Vec3 relative = middle.subtract(EYE);
            Vector4f clip = new Vector4f((float)relative.x, (float)relative.y, (float)relative.z, 1.0F).mul(view).mul(projection);
            require(Math.abs(clip.x / clip.w) < 1.0E-5 && Math.abs(clip.y / clip.w) < 1.0E-5,
               "Unprojected crosshair ray misses the rendered screen center with bob/hurt-camera transforms");
            require(clip.w > 0.0F, "Crosshair ray points behind the rendered camera");
         }
      }
      require(Ray.screenCenter(EYE, null, projections[0], EYE, 3.0) == null, "A missing camera snapshot permits an attack");
      require(Ray.screenCenter(EYE, new Matrix4f().zero(), projections[0], EYE, 3.0) == null,
         "Singular camera matrices permit an attack");
   }

   private static void verifyExactAim() {
      Ray ray = Ray.aimed(EYE, FORWARD, 3.0);
      AABB beside = box(0.31, 2.0);
      require(beside.inflate(0.3).clip(ray.origin(), ray.end()).isPresent(), "Regression fixture does not reproduce a margin-only hit");
      require(hit(ray, beside) == null, "A ray missing the real hitbox still hits the expanded vanilla margin");
      require(hit(ray, box(-0.31, 2.0)) == null, "A target beside the opposite edge is attacked");
      require(hit(ray, new AABB(-0.3, 1.7, 2.0, 0.3, 2.7, 2.6)) == null, "A target above the crosshair is attacked");
      require(hit(ray, new AABB(-0.3, 0.0, 2.0, 0.3, 1.5, 2.6)) == null, "A target below the crosshair is attacked");
      require(hit(ray, box(0.0, -2.6)) == null, "A target behind the player is attacked");
      require(hit(Ray.aimed(EYE, new Vec3(1.0, 0.0, 0.0), 3.0), box(0.0, 2.0)) == null,
         "Rotating away keeps the old crosshair target");
      require(hit(ray, box(0.2999, 2.0)) != null, "A true intersection just inside the hitbox is rejected");
      Ray reverse = Ray.aimed(EYE, FORWARD.scale(-1.0), 3.0);
      require(hit(reverse, new AABB(-0.3, 0.0, -3.6, 0.3, 1.8, -3.0)) != null,
         "Range boundary depends on the direction of the ray");
   }

   private static void verifyCameraAndMotion() {
      Ray player = Ray.aimed(EYE, FORWARD, 3.0);
      Ray camera = Ray.aimed(EYE.add(0.0, 0.0, -4.0), FORWARD, 7.0);
      Candidate<Object> stable = candidate(TARGET, box(0.0, 2.5), box(0.0, 2.5));
      require(pick(player, camera, List.of(stable), CLEAR, CLEAR) != null,
         "Third-person camera distance is incorrectly deducted from player reach");
      Candidate<Object> tooFar = candidate(TARGET, box(0.0, 3.01), box(0.0, 3.01));
      require(pick(player, camera, List.of(tooFar), CLEAR, CLEAR) == null, "Third-person camera extends player attack reach");
      Ray freeLookAway = Ray.aimed(EYE, new Vec3(1.0, 0.0, 0.0), 3.0);
      require(pick(player, freeLookAway, List.of(stable), CLEAR, CLEAR) == null,
         "Player rotation allows a hit while the visible camera points elsewhere");
      require(pick(freeLookAway, player, List.of(stable), CLEAR, CLEAR) == null,
         "Camera-only aim allows a hit while the actual player looks elsewhere");
      Candidate<Object> movedOnScreen = candidate(TARGET, box(0.0, 2.0), box(1.0, 2.0));
      require(pick(player, player, List.of(movedOnScreen), CLEAR, CLEAR) == null,
         "Current tick hitbox allows a hit while the rendered target is outside the crosshair");
      Candidate<Object> movedInWorld = candidate(TARGET, box(1.0, 2.0), box(0.0, 2.0));
      require(pick(player, player, List.of(movedInWorld), CLEAR, CLEAR) == null,
         "Rendered target allows a hit after its current hitbox leaves the ray");
      Object other = new Object();
      Candidate<Object> swapA = candidate(TARGET, box(0.0, 1.0), box(0.0, 2.0));
      Candidate<Object> swapB = candidate(other, box(0.0, 2.0), box(0.0, 1.0));
      require(pick(player, player, List.of(swapA, swapB), CLEAR, CLEAR) == null,
         "Live and rendered rays hit different players but the attack still fires");
      for (double alpha : new double[]{0.0, 0.1, 0.5, 0.9, 1.0}) {
         AABB moving = box(0.0, 2.5);
         Candidate<Object> interpolation = candidate(TARGET, moving, moving.move(0.0, 0.0, (alpha - 1.0) * 0.2));
         require(pick(player, player, List.of(interpolation), CLEAR, CLEAR) != null,
            "Legitimate interpolated forward movement is rejected at " + alpha);
      }
   }

   private static void verifyOcclusion() {
      Ray ray = Ray.aimed(EYE, FORWARD, 3.0);
      Candidate<Object> target = candidate(TARGET, box(0.0, 2.0), box(0.0, 2.0));
      require(pick(ray, ray, List.of(target), 1.0, CLEAR) == null, "A wall before the player hit is ignored");
      require(pick(ray, ray, List.of(target), CLEAR, 1.0) == null, "A wall before the visible camera hit is ignored");
      require(pick(ray, ray, List.of(target), 4.0, 4.0) == null, "A target exactly on a blocking surface wins over the wall");
      require(pick(ray, ray, List.of(target), 6.25, 6.25) != null, "A wall behind the hitbox blocks a valid hit");
      require(pick(ray, ray, List.of(target), CLEAR, CLEAR) != null, "Disabled wall filtering still blocks the target");
      Object front = new Object();
      Candidate<Object> frontEntity = candidate(front, box(0.0, 1.0), box(0.0, 1.0));
      Hit<Object> nearest = pick(ray, ray, List.of(target, frontEntity), CLEAR, CLEAR);
      require(nearest != null && nearest.entity() == front, "Selection attacks through a nearer entity or depends on entity-list order");
   }

   private static void verifyResetTargetLeavesAim() {
      Ray initialRay = Ray.aimed(EYE, FORWARD, 3.0);
      Candidate<Object> target = candidate(TARGET, box(0.0, 2.0), box(0.0, 2.0));
      TriggerTiming timing = new TriggerTiming();
      Hit<Object> first = pick(initialRay, initialRay, List.of(target), CLEAR, CLEAR);
      timing.beginReset(first.entity(), 0, 5);
      timing.inputTick(1);
      timing.movementSent(true, true);
      require(timing.canAttackReset(TARGET), "Sprint-reset fixture never becomes ready");
      Ray turnedAway = Ray.aimed(EYE, new Vec3(1.0, 0.0, 0.0), 3.0);
      require(pick(turnedAway, turnedAway, List.of(target), CLEAR, CLEAR) == null,
         "Ready sprint reset reuses a cached target after the aim changes");
      timing.cancelReset();
      require(!timing.canAttackReset(TARGET) && !timing.releasing(), "Lost aim leaves a delayed attack/input suppression active");
   }

   private static AABB box(double x, double nearZ) {
      return new AABB(x - 0.3, 0.0, nearZ, x + 0.3, 1.8, nearZ + 0.6);
   }

   private static Candidate<Object> candidate(Object entity, AABB current, AABB rendered) {
      return new Candidate<>(entity, current, rendered, false);
   }

   private static Hit<Object> hit(Ray ray, AABB box) {
      return pick(ray, ray, List.of(candidate(TARGET, box, box)), CLEAR, CLEAR);
   }

   private static Hit<Object> pick(Ray player, Ray camera, List<Candidate<Object>> candidates, double playerWall, double cameraWall) {
      return TriggerRaycast.pick(player, camera, candidates, playerWall, cameraWall);
   }

   private static void require(boolean condition, String message) {
      assertions++;
      if (!condition) throw new AssertionError(message);
   }
}
