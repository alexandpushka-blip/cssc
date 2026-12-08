package tech.templar.world;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Predicate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Intent memory: weighted, visible local-space points with non-cyclic transitions. */
public final class DroidMultipoint {
   public static final int POINT_COUNT = 100;
   public static final int HISTORY_SIZE = 16;
   public enum Zone { HEAD, UPPER_BODY, BODY, SHOULDER, ARM, LOWER_BODY, LEGS }
   private record Anchor(Zone zone, double x, double y, double z, double weight) { }
   private static final List<Anchor> ANCHORS = anchors();

   private static List<Anchor> anchors() {
      List<Anchor> anchors = new ArrayList<>(List.of(
      new Anchor(Zone.HEAD, .50, .91, .50, .85), new Anchor(Zone.HEAD, .30, .87, .42, .70),
      new Anchor(Zone.HEAD, .70, .87, .58, .70), new Anchor(Zone.UPPER_BODY, .50, .75, .50, 1.25),
      new Anchor(Zone.UPPER_BODY, .37, .72, .38, 1.10), new Anchor(Zone.UPPER_BODY, .63, .72, .62, 1.10),
      new Anchor(Zone.SHOULDER, .24, .73, .49, .90), new Anchor(Zone.SHOULDER, .76, .73, .51, .90),
      new Anchor(Zone.BODY, .50, .60, .50, 1.35), new Anchor(Zone.BODY, .38, .57, .42, 1.15),
      new Anchor(Zone.BODY, .62, .57, .58, 1.15), new Anchor(Zone.ARM, .17, .55, .50, .65),
      new Anchor(Zone.ARM, .83, .55, .50, .65), new Anchor(Zone.LOWER_BODY, .40, .40, .47, .75),
      new Anchor(Zone.LOWER_BODY, .60, .40, .53, .75), new Anchor(Zone.LEGS, .32, .20, .50, .40),
       new Anchor(Zone.LEGS, .68, .20, .50, .40), new Anchor(Zone.LEGS, .50, .10, .50, .30)));
      // Low-discrepancy volume coverage in addition to the anatomical anchors.
      for (int i = 1; anchors.size() < POINT_COUNT; i++) {
         double x = .10 + .80 * radicalInverse(i, 2), y = .08 + .86 * radicalInverse(i, 3);
         double z = .10 + .80 * radicalInverse(i, 5);
         Zone zone = y > .82 ? Zone.HEAD : y > .68 ? x < .28 || x > .72 ? Zone.SHOULDER : Zone.UPPER_BODY
            : y > .44 ? x < .24 || x > .76 ? Zone.ARM : Zone.BODY : y > .28 ? Zone.LOWER_BODY : Zone.LEGS;
         double weight = switch (zone) {
            case HEAD -> .80; case UPPER_BODY -> 1.25; case BODY -> 1.35; case SHOULDER -> .90;
            case ARM -> .65; case LOWER_BODY -> .75; case LEGS -> .40;
         };
         anchors.add(new Anchor(zone, x, y, z, weight));
      }
      return List.copyOf(anchors);
   }

   private static double radicalInverse(int value, int base) {
      double result = 0.0, fraction = 1.0 / base;
      while (value > 0) { result += value % base * fraction; value /= base; fraction /= base; }
      return result;
   }

   public static final class Point {
      public final int id;
      public final Zone zone;
      public final Vec3 local;
      public final double weight;
      public long lastUsed = Long.MIN_VALUE;
      public double previousDistance;
      private Point(int id, Zone zone, Vec3 local, double weight) {
         this.id = id; this.zone = zone; this.local = local; this.weight = weight;
      }
   }

   public record Visit(int id, Zone zone, Vec3 local, long time, double transition) { }
   public record Context(long now, AABB box, Vec3 eye, float yaw, float pitch, double range,
                         Vec3 relativeVelocity, boolean attacking, double focusDistance, Predicate<Vec3> visible) { }
   private final ArrayDeque<Visit> history = new ArrayDeque<>();
   private final List<Point> points = new ArrayList<>();
   private SplittableRandom random = new SplittableRandom(1L);
   private Point current;
   private Point previous;
   private int generation;
   private int used;
   private long lastLargeTransition = Long.MIN_VALUE;

   public void reset(long seed) {
      this.clear();
      this.random = new SplittableRandom(seed);
      this.regenerate();
   }

   public void clear() {
      this.history.clear(); this.points.clear();
      this.current = this.previous = null;
      this.generation = this.used = 0;
      this.lastLargeTransition = Long.MIN_VALUE;
   }

   private void regenerate() {
      this.points.clear();
      this.generation++;
      this.used = 0;
      int index = 0;
      for (Anchor anchor : ANCHORS) {
         Vec3 local = new Vec3(anchor.x + this.random.nextDouble(-.035, .035),
            anchor.y + this.random.nextDouble(-.025, .025), anchor.z + this.random.nextDouble(-.04, .04));
          this.points.add(new Point(this.generation * POINT_COUNT + index++, anchor.zone, local,
            anchor.weight * this.random.nextDouble(.88, 1.12)));
      }
   }

   public Point select(Context context) {
      if (this.points.isEmpty()) this.regenerate();
      if (this.used >= Math.ceil(this.points.size() * .75)) this.regenerate();
      boolean adapting = this.lastLargeTransition != Long.MIN_VALUE && context.now - this.lastLargeTransition < 240_000_000L;
      double roll = this.random.nextDouble();
      int preferredSize = adapting || roll < .82 ? 0 : roll < .98 ? 1 : 2;
      List<Point> available = new ArrayList<>();
      List<Double> weights = new ArrayList<>();
      double total = 0.0;
      for (Point point : this.points) {
         Vec3 world = AimGeometry.world(point.local, context.box);
         if (world.distanceToSqr(context.eye) > context.range * context.range || !context.visible.test(world)) continue;
         double distance = this.current == null ? 0.0 : point.local.distanceTo(this.current.local);
         point.previousDistance = distance;
         if (this.current != null && distance < .075 || this.repeats(point)) continue;
         float[] angles = AimGeometry.angles(context.eye, world);
         double angularCost = AimGeometry.error(context.yaw, context.pitch, angles[0], angles[1]);
         int size = distance <= .29 ? 0 : distance <= .57 ? 1 : 2;
         double transition = this.current == null ? 1.0 : size == preferredSize ? 1.0 : size < preferredSize ? .35 : .025;
         if (adapting && size > 0) transition *= .02;
         double recent = point.lastUsed == Long.MIN_VALUE ? 1.0 : Math.clamp((context.now - point.lastUsed) / 1.4E9, .02, 1.0);
         long zoneUses = this.history.stream().filter(visit -> visit.zone == point.zone).count();
         double recencyWeight = recent / (1.0 + zoneUses * .8);
         boolean safeZone = point.local.y > .36 && point.local.y < .80;
         double attackWeight = context.attacking ? safeZone ? 2.2 : .24 : 1.0;
         Vec3 side = world.subtract(context.box.getCenter());
         double motionWeight = 1.0 + Math.clamp(side.dot(context.relativeVelocity) * .12, -.2, .2);
         double distanceWeight = context.eye.distanceTo(context.box.getCenter()) < context.focusDistance + 1.0
            ? safeZone ? 1.4 : .65 : 1.0;
         double weight = point.weight * Math.exp(-angularCost / 23.0) * transition * recencyWeight
            * attackWeight * motionWeight * distanceWeight;
         available.add(point); weights.add(weight); total += weight;
      }
      if (available.isEmpty()) return this.current != null && context.visible.test(AimGeometry.world(this.current.local, context.box))
         && AimGeometry.world(this.current.local, context.box).distanceToSqr(context.eye) <= context.range * context.range ? this.current : null;
      double choice = this.random.nextDouble() * total;
      Point selected = available.getLast();
      for (int i = 0; i < available.size(); i++) {
         choice -= weights.get(i);
         if (choice <= 0.0) { selected = available.get(i); break; }
      }
      this.previous = this.current;
      this.current = selected;
      if (selected.lastUsed == Long.MIN_VALUE) this.used++;
      selected.lastUsed = context.now;
      if (selected.previousDistance > .57) this.lastLargeTransition = context.now;
      this.history.addLast(new Visit(selected.id, selected.zone, selected.local, context.now, selected.previousDistance));
      while (this.history.size() > HISTORY_SIZE) this.history.removeFirst();
      return selected;
   }

   private boolean repeats(Point candidate) {
      List<Visit> recent = List.copyOf(this.history);
      int size = recent.size();
      if (size >= 2 && candidate.local.distanceTo(recent.get(size - 2).local) < .09) return true;
      int recentZoneUses = 0;
      for (int i = Math.max(0, size - 8); i < size; i++) if (recent.get(i).zone == candidate.zone) recentZoneUses++;
      if (recentZoneUses >= 4) return true;
      // Reject a recurring suffix of two to four zones/nearby points, including ABAB.
      for (int length = 2; length <= 4 && size >= length * 2 - 1; length++) {
         boolean same = candidate.zone == recent.get(size - length).zone;
         for (int offset = 1; same && offset < length; offset++) {
            same = recent.get(size - offset).zone == recent.get(size - length - offset).zone;
         }
         if (same) return true;
      }
      return false;
   }

   public static Vec3 visiblePoint(AABB box, Vec3 eye, double range, Predicate<Vec3> visible) {
      for (Anchor anchor : ANCHORS) {
         Vec3 point = AimGeometry.world(new Vec3(anchor.x, anchor.y, anchor.z), box);
         if (point.distanceToSqr(eye) <= range * range && visible.test(point)) return point;
      }
      Vec3 nearest = AimGeometry.clamp(eye, AimGeometry.inset(box));
      return nearest.distanceToSqr(eye) <= range * range && visible.test(nearest) ? nearest : null;
   }

   public Point current() { return this.current; }
   public Point previous() { return this.previous; }
   public int generation() { return this.generation; }
   public List<Point> points() { return List.copyOf(this.points); }
   public List<Visit> history() { return List.copyOf(this.history); }
   public long lastLargeTransition() { return this.lastLargeTransition; }
}
