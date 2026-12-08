import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import tech.templar.util.player.TriggerRaycast;
import tech.templar.util.player.TriggerRaycast.Candidate;
import tech.templar.util.player.TriggerRaycast.Ray;
import tech.templar.world.MouseQuantizer;
import tech.templar.world.AimGeometry;
import tech.templar.world.DroidMultipoint;
import tech.templar.world.DroidRotationController;
import tech.templar.world.AimRotationController.Frame;
import tech.templar.world.AimRotationController.Output;
import tech.templar.world.DroidRotationController.Phase;

public final class DroidRotationVerification {
   private static final Object TARGET = new Object();
   private static final Vec3 EYE = new Vec3(0.0, 1.62, 0.0);
   private static final Predicate<Vec3> VISIBLE = point -> true;
   private static final long SECOND = 1_000_000_000L;
   private static int assertions;
   private static final List<String> RESULTS = new ArrayList<>();

   public static void main(String[] args) {
      verifyMultipoints();
      verifyHistoryAndReaction();
      verifyBoundariesAndLifetime();
      verifyAnglesAndBudgets();
      for (int fps : new int[]{30, 60, 144, 240}) {
         simulate("stationary", fps, .15F, 0);
         simulate("lateral", fps, .15F, 1);
         simulate("reversals", fps, .15F, 2);
         simulate("orbit+jump", fps, .15F, 3);
      }
      for (float gcd : new float[]{.0096F, .6F, 1.2F}) simulate("GCD=" + gcd, 144, gcd, 1);
      verifyPartialVisibility();
      for (String result : RESULTS) System.out.println(result);
      System.out.println("PASS: " + assertions + " Droid checks; stationary/moving/reversing targets; bounded prediction; multipoint memory/regeneration; reaction; focus; speed/acceleration; GCD ray safety; attack gates; 30/60/144/240 FPS");
   }

   private static void verifyMultipoints() {
      for (long seed : new long[]{1L, 25L, 738L}) {
         DroidMultipoint selector = new DroidMultipoint();
          selector.reset(seed);
          require(selector.points().size() == 100, "Multipoint set must contain exactly 100 points");
         AABB box = box(Vec3.ZERO);
         List<Vec3> firstSet = selector.points().stream().map(point -> point.local).toList();
         List<DroidMultipoint.Point> choices = new ArrayList<>();
         float yaw = 0.0F, pitch = 10.0F;
         int small = 0, large = 0;
         Set<DroidMultipoint.Zone> zones = EnumSet.noneOf(DroidMultipoint.Zone.class);
         long time = SECOND;
         for (int i = 0; i < 420; i++) {
            time += 150_000_000L;
            DroidMultipoint.Point selected = selector.select(new DroidMultipoint.Context(time, box, EYE, yaw, pitch,
               3.0, new Vec3(.3, 0.0, .1), false, .55, VISIBLE));
            require(selected != null, "Visible multipoint set becomes unusable");
            require(box.contains(AimGeometry.world(selected.local, box)), "Multipoint leaves the real hitbox");
            require(selected.lastUsed <= time && selected.weight > 0.0, "Point metadata is missing");
            zones.add(selected.zone);
            if (!choices.isEmpty() && choices.getLast() != selected) {
               double transition = choices.getLast().local.distanceTo(selected.local);
               require(transition >= .075 - 1.0E-8, "An immediate near-identical point is selected");
               if (transition <= .29) small++;
               if (transition > .57) {
                  large++;
                  if (choices.size() >= 2) require(choices.getLast().previousDistance <= .57,
                     "A large transition is immediately followed by another large transition");
               }
               if (choices.size() >= 3) {
                  var a = choices.get(choices.size() - 3);
                  var b = choices.get(choices.size() - 2);
                  var c = choices.getLast();
                  require(!(a.id == c.id && b.id == selected.id), "ABAB multipoint cycle");
               }
            }
            choices.add(selected);
            float[] aim = AimGeometry.angles(EYE, AimGeometry.world(selected.local, box));
            yaw = aim[0]; pitch = aim[1];
            require(selector.history().size() <= 16, "Intent history grows without bound");
            for (var candidate : selector.points()) {
               require(candidate.local.x > 0.0 && candidate.local.x < 1.0 && candidate.local.y > 0.0 && candidate.local.y < 1.0
                  && candidate.local.z > 0.0 && candidate.local.z < 1.0, "Regenerated point is outside local bounds");
            }
         }
         require(small > 230, "Most multipoint transitions are not small: " + small);
         require(large < 45, "Large multipoint transitions are too common: " + large);
         require(zones.size() >= 5, "Intent repeatedly uses too few hitbox regions: " + zones);
         require(selector.generation() > 1, "Used point sets are never regenerated");
         require(!firstSet.equals(selector.points().stream().map(point -> point.local).toList()),
            "A new set exactly duplicates the previous set");
         RESULTS.add("Multipoints seed=" + seed + ": small=" + small + ", large=" + large + ", zones=" + zones.size()
            + ", sets=" + selector.generation());
      }
   }

   private static void verifyHistoryAndReaction() {
       DroidRotationController controller = new DroidRotationController();
      MouseQuantizer quantizer = new MouseQuantizer();
      long now = SECOND;
      float yaw = 0.0F, pitch = 0.0F;
      for (int tick = 0; tick < 20; tick++) {
         Vec3 position = new Vec3(tick * .04, 0.0, 0.0);
         controller.prepare(frame(TARGET, now, tick, position, new Vec3(.8, 0.0, 0.0), yaw, pitch, false, VISIBLE));
         Output output = controller.rotate(yaw, pitch, 1.0F, quantizer, .15F);
         yaw = output.yaw(); pitch = output.pitch(); now += 50_000_000L;
      }
      require(controller.snapshot().samples() == 8, "Target position history is not capped at eight samples");
      require(controller.snapshot().velocity().x > .5, "Several positions do not produce a stable velocity estimate");
      require(controller.snapshot().prediction().x > 0.0, "Stable movement never enables bounded prediction");
      int switches = controller.snapshot().switches();
      List<Double> holds = controller.recentHolds();
      Frame duplicate = frame(TARGET, now - 50_000_000L, 19, new Vec3(.76, 0.0, 0.0), new Vec3(.8, 0.0, 0.0), yaw, pitch, false, VISIBLE);
      for (int i = 0; i < 50; i++) controller.prepare(duplicate);
      require(controller.snapshot().samples() == 8 && controller.snapshot().switches() == switches && holds.equals(controller.recentHolds()),
         "Repeated calls at the same time resample attention or target history");
      controller.prepare(frame(TARGET, now, 20, new Vec3(.72, 0.0, 0.0), new Vec3(-.8, 0.0, 0.0), yaw, pitch, false, VISIBLE));
       require(controller.snapshot().reactionMillis() == 0.0, "Droid still delays direction-change reaction");
      require(controller.snapshot().prediction().length() <= .24 + 1.0E-8, "Prediction exceeds its spatial cap after reversal");
      require(controller.snapshot().velocity().x > -.8, "Target direction is copied instantly");
      controller.prepare(frame(TARGET, now + 50_000_000L, 21, new Vec3(8.0, 0.0, 0.0), Vec3.ZERO, yaw, pitch, false, VISIBLE));
      require(controller.snapshot().samples() == 1 && controller.snapshot().prediction().length() < .001,
         "A teleport reuses the former trajectory");
   }

   private static void verifyBoundariesAndLifetime() {
       DroidRotationController controller = new DroidRotationController();
      MouseQuantizer quantizer = new MouseQuantizer();
      long now = SECOND;
      float yaw = 0.0F, pitch = 0.0F;
      boolean allowed = false;
      for (int i = 0; i < 150; i++) {
         controller.prepare(frame(TARGET, now, i / 3, Vec3.ZERO, Vec3.ZERO, yaw, pitch, true, VISIBLE));
         Output output = controller.rotate(yaw, pitch, 1.0F / 3.0F, quantizer, .15F);
         yaw = output.yaw(); pitch = output.pitch();
         if (output.attackAllowed()) { allowed = true; break; }
         now += 16_666_667L;
      }
      require(allowed, "A stationary visible target never becomes safe to attack");
      AABB targetBox = box(Vec3.ZERO);
      require(controller.allowsAttack(TARGET, now, EYE, targetBox, 3.0, yaw, pitch, VISIBLE), "Final stable ray is rejected");
      require(!controller.allowsAttack(TARGET, now, EYE, targetBox, 3.0, yaw + 35.0F, pitch, VISIBLE),
         "Desired Aim alone allows a hit while Current Aim misses");
      require(!controller.allowsAttack(TARGET, now, EYE, targetBox, 1.0, yaw, pitch, VISIBLE), "Attack gate ignores range");
      require(!controller.allowsAttack(TARGET, now, EYE, targetBox, 3.0, yaw, pitch, point -> false), "Attack gate ignores occlusion");
      require(!controller.allowsAttack(new Object(), now, EYE, targetBox, 3.0, yaw, pitch, VISIBLE), "New target inherits old aim permission");
      require(!controller.allowsAttack(TARGET, now + 100_000_001L, EYE, targetBox, 3.0, yaw, pitch, VISIBLE), "Stale perception permits a hit");
      float[] lowerBody = AimGeometry.angles(EYE, new Vec3(0.0, .65, 2.5));
      require(controller.allowsAttack(TARGET, now, EYE, targetBox, 3.0, lowerBody[0], lowerBody[1], VISIBLE),
         "An attack requires the exact chosen Multipoint instead of another valid hitbox region");
      controller.attacked(now);
      require(!controller.allowsAttack(TARGET, now, EYE, targetBox, 3.0, yaw, pitch, VISIBLE), "One stable sample allows repeated hits");
      controller.reset();
      require(controller.rotateVector() == null && controller.snapshot().samples() == 0
         && controller.multipoint().history().isEmpty() && controller.multipoint().current() == null
         && !controller.allowsAttack(TARGET, now, EYE, targetBox, 3.0, yaw, pitch, VISIBLE), "Reset retains target memory or attack permission");
      require(controller.prepare(frame(TARGET, now + SECOND, 50, Vec3.ZERO, Vec3.ZERO, Float.NaN, 0.0F, false, VISIBLE)) == null,
         "Nonfinite rotation enters the controller");
      require(controller.prepare(frame(TARGET, now + SECOND, 50, Vec3.ZERO, Vec3.ZERO, 0.0F, 0.0F, false, point -> false)) == null,
         "Fully occluded target produces an attack point");
   }

   private static void verifyAnglesAndBudgets() {
      for (float yaw : new float[]{-179.5F, 179.5F, -540.0F, 540.0F}) {
         for (float pitch : new float[]{-90.0F, -89.0F, 89.0F, 90.0F}) {
             DroidRotationController controller = new DroidRotationController();
            MouseQuantizer quantizer = new MouseQuantizer();
            controller.prepare(frame(TARGET, SECOND, Integer.MAX_VALUE, Vec3.ZERO, Vec3.ZERO, yaw, pitch, true, VISIBLE));
            Output output = controller.rotate(yaw, pitch, 1.0F, quantizer, .6F);
            require(Float.isFinite(output.yaw()) && Math.abs(output.pitch()) <= 90.0F, "Yaw wrap/pitch pole produces invalid angles");
            require(Math.abs(output.yaw() - yaw) <= 38.001 && mouseCount(output.yaw() - yaw, .6F)
               && mouseCount(output.pitch() - pitch, .6F), "Wrapped rotation bypasses speed or mouse count constraints");
            controller.prepare(frame(TARGET, SECOND + 50_000_000L, Integer.MIN_VALUE, Vec3.ZERO, Vec3.ZERO,
               output.yaw(), output.pitch(), true, VISIBLE));
            require(controller.snapshot().samples() == 2, "Tick overflow corrupts position history");
         }
      }
      for (float base : new float[]{0.0F, 5.0F, 12.0F, 52.0F}) {
          DroidRotationController controller = new DroidRotationController();
         MouseQuantizer quantizer = new MouseQuantizer();
          controller.prepare(frame(TARGET, SECOND, 0, Vec3.ZERO, Vec3.ZERO, 80.0F, -20.0F, true, VISIBLE));
          Output output = controller.rotate(80.0F, -20.0F, 1.0F, quantizer, .15F, base, base);
          if (base > 0.0F) require(output.yaw() != 80.0F && controller.snapshot().reactionMillis() == 0.0,
             "Droid waits instead of starting to turn on the first target update");
         require(Math.abs(output.yaw() - 80.0F) <= base * output.smoothFactor() + .001
            && Math.abs(output.pitch() + 20.0F) <= base * output.smoothFactor() + .001,
            "Droid ignores RotationBuilder's base speed/smoothing budget");
      }
       DroidRotationController controller = new DroidRotationController();
      controller.prepare(frame(TARGET, SECOND, 0, Vec3.ZERO, Vec3.ZERO, 0.0F, 0.0F, false, VISIBLE));
      controller.prepare(frame(new Object(), SECOND + 50_000_000L, 1, Vec3.ZERO, Vec3.ZERO, 0.0F, 0.0F, false, VISIBLE));
      require(controller.snapshot().samples() == 1 && controller.multipoint().history().size() == 1,
         "New target inherits the old movement or intent history");
   }

   private static void simulate(String label, int fps, float gcd, int motion) {
       DroidRotationController controller = new DroidRotationController();
      MouseQuantizer quantizer = new MouseQuantizer();
      float yaw = 76.0F, pitch = -24.0F;
      double previousFocus = .5, previousSpeed = 31.5;
      int counted = 0, hits = 0, attacks = 0;
      Set<Phase> phases = EnumSet.noneOf(Phase.class);
      for (int update = 0; update <= fps * 7; update++) {
         double time = (double)update / fps;
         int tick = (int)Math.floor(time * 20.0);
         double sampled = tick / 20.0;
         Vec3 position = position(motion, sampled);
         Vec3 velocity = position(motion, sampled + .05).subtract(position).scale(20.0);
         long now = SECOND + (long)(time * SECOND);
         controller.prepare(frame(TARGET, now, tick, position, velocity, yaw, pitch, true, VISIBLE));
         Output output = controller.rotate(yaw, pitch, update == 0 ? 0.0F : 20.0F / fps, quantizer, gcd);
         require(Float.isFinite(output.yaw()) && Float.isFinite(output.pitch()) && output.pitch() >= -90.0F && output.pitch() <= 90.0F,
            label + ": nonfinite or invalid output");
         require(Math.abs(output.yaw() - yaw) <= output.effectiveYawLimit() * (20.0 / fps) + gcd * .52 + .001,
            label + ": final yaw exceeds the effective speed after smoothing/GCD");
         require(Math.abs(output.pitch() - pitch) <= output.effectivePitchLimit() * (20.0 / fps) + gcd * .52 + .001,
            label + ": final pitch exceeds its independent speed budget");
         require(mouseCount(output.yaw() - yaw, gcd) && mouseCount(output.pitch() - pitch, gcd),
            label + ": safety correction bypasses GCD");
         yaw = output.yaw(); pitch = output.pitch();
         var snapshot = controller.snapshot();
         phases.add(snapshot.phase());
         require(snapshot.holdMillis() >= 10.0 && snapshot.holdMillis() <= 150.0, "Hold time leaves 10-150ms");
         require(snapshot.focusDistance() >= .1 && snapshot.focusDistance() <= 1.5, "Focus distance leaves 0.1-1.5 blocks");
         require(Math.abs(snapshot.focusDistance() - previousFocus) <= .8 / fps + .0001, "Focus jumps between updates");
         require(snapshot.speed() >= 30.0 && snapshot.speed() <= 38.0, "Effective speed cap leaves 30-38 degrees/tick");
         require(previousSpeed - snapshot.speed() <= 29.0 / fps + .0002, "Correction speed instantly drops to tracking speed");
         require(snapshot.prediction().length() <= .24 + 1.0E-8, "Prediction exceeds 0.24 blocks");
         require(snapshot.samples() <= 8 && controller.multipoint().history().size() <= 16 && controller.recentHolds().size() <= 8,
            "Droid history grows without bound");
         previousFocus = snapshot.focusDistance(); previousSpeed = snapshot.speed();
         if (time > 1.0) {
            counted++;
            if (rayHits(yaw, pitch, box(position), 3.0)) hits++;
            if (controller.allowsAttack(TARGET, now, EYE, box(position), 3.0, yaw, pitch, VISIBLE)) {
               attacks++;
               require(rayHits(yaw, pitch, box(position), 3.0), "Attack allowed with a final GCD ray outside the hitbox");
            }
         }
      }
      double hitRate = (double)hits / counted;
      require(hitRate >= (motion == 0 ? .97 : .72), label + " @ " + fps + " FPS hit ratio=" + hitRate);
      require(attacks > fps, label + ": moving or stationary target never stabilizes enough to attack");
       require(phases.contains(Phase.CORRECTING) && phases.contains(Phase.ATTACKING),
         label + ": missing situation-driven states " + phases);
      RESULTS.add(label + " @ " + fps + " FPS: final ray hits=" + String.format(java.util.Locale.ROOT, "%.1f%%", hitRate * 100.0)
         + ", attack windows=" + attacks + ", point switches=" + controller.snapshot().switches());
   }

   private static void verifyPartialVisibility() {
       DroidRotationController controller = new DroidRotationController();
      MouseQuantizer quantizer = new MouseQuantizer();
      Predicate<Vec3> headVisible = point -> point.y > 1.43;
      float yaw = 10.0F, pitch = -8.0F;
      int hits = 0;
      for (int frame = 0; frame < 240; frame++) {
         long now = SECOND + frame * 16_666_667L;
         Vec3 point = controller.prepare(frame(TARGET, now, frame / 3, Vec3.ZERO, Vec3.ZERO, yaw, pitch, true, headVisible));
         require(point != null && headVisible.test(point), "A visible head is ignored while the torso is hidden");
         Output output = controller.rotate(yaw, pitch, 1.0F / 3.0F, quantizer, .15F);
         yaw = output.yaw(); pitch = output.pitch();
         if (output.attackAllowed()) {
            Vec3 hit = AimGeometry.hit(EYE, yaw, pitch, box(Vec3.ZERO), 3.0);
            require(hit != null && headVisible.test(hit), "Occluded torso permits an attack");
            hits++;
         }
      }
      require(hits > 120, "Partially visible target never becomes attackable");
   }

   private static Vec3 position(int motion, double seconds) {
      return switch (motion) {
         case 1 -> new Vec3(Math.sin(seconds * 1.4) * .62, 0.0, Math.sin(seconds * .6) * .08);
         case 2 -> new Vec3((Math.abs((seconds * 1.1) % 2.0 - 1.0) - .5) * .9, 0.0, 0.0);
         case 3 -> new Vec3(Math.sin(seconds * 2.3) * .65, Math.max(0.0, Math.sin(seconds * 2.1)) * .35,
            Math.cos(seconds * 2.3) * .13);
         default -> Vec3.ZERO;
      };
   }

   private static Frame frame(Object target, long now, int tick, Vec3 position, Vec3 velocity,
                              float yaw, float pitch, boolean attacking, Predicate<Vec3> visible) {
      return new Frame(target, 7183L, now, tick, box(position), position, velocity, Vec3.ZERO, EYE, yaw, pitch, 3.0, attacking, visible);
   }

   private static AABB box(Vec3 position) { return new AABB(-.3, 0.0, 2.30, .3, 1.80, 2.90).move(position); }

   private static boolean rayHits(float yaw, float pitch, AABB box, double range) {
      Ray ray = Ray.aimed(EYE, Vec3.directionFromRotation(pitch, yaw), range);
      return TriggerRaycast.pickAim(ray, ray, List.of(new Candidate<>(TARGET, box, box, true)),
         Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY) != null;
   }

   private static boolean mouseCount(float delta, float gcd) { return Math.abs(delta / gcd - Math.round(delta / gcd)) < .003; }
   private static void require(boolean condition, String message) { assertions++; if (!condition) throw new AssertionError(message); }
}
