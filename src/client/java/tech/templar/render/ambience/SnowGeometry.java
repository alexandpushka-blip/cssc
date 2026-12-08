package tech.templar.render.ambience;

import java.util.ArrayList;
import java.util.List;

/** Pure, column-local geometry. Polygon vertices run counterclockwise in X/Z. */
public final class SnowGeometry {
   private static final double EPSILON = 1.0E-10;

   private SnowGeometry() {
   }

   public record Point(double x, double z) {
   }

   public record Rect(double minX, double minZ, double maxX, double maxZ) {
      public boolean contains(double x, double z) {
         return x >= minX - EPSILON && x <= maxX + EPSILON
            && z >= minZ - EPSILON && z <= maxZ + EPSILON;
      }

      public List<Point> polygon() {
         return List.of(new Point(minX, minZ), new Point(maxX, minZ),
            new Point(maxX, maxZ), new Point(minX, maxZ));
      }
   }

   public static Rect intersection(Rect a, Rect b) {
      double x0 = Math.max(a.minX, b.minX);
      double z0 = Math.max(a.minZ, b.minZ);
      double x1 = Math.min(a.maxX, b.maxX);
      double z1 = Math.min(a.maxZ, b.maxZ);
      return x1 - x0 > EPSILON && z1 - z0 > EPSILON ? new Rect(x0, z0, x1, z1) : null;
   }

   /** Disjoint rectangular pieces, used to find the exposed collision-shape envelope. */
   public static List<Rect> subtractRectangles(List<Rect> subjects, Rect cutter) {
      List<Rect> result = new ArrayList<>(subjects.size() + 3);
      for (Rect subject : subjects) {
         Rect overlap = intersection(subject, cutter);
         if (overlap == null) {
            result.add(subject);
            continue;
         }
         addRect(result, subject.minX, subject.minZ, overlap.minX, subject.maxZ);
         addRect(result, overlap.maxX, subject.minZ, subject.maxX, subject.maxZ);
         addRect(result, overlap.minX, subject.minZ, overlap.maxX, overlap.minZ);
         addRect(result, overlap.minX, overlap.maxZ, overlap.maxX, subject.maxZ);
      }
      return result;
   }

   private static void addRect(List<Rect> result, double x0, double z0, double x1, double z1) {
      if (x1 - x0 > EPSILON && z1 - z0 > EPSILON) {
         result.add(new Rect(x0, z0, x1, z1));
      }
   }

   public static List<Point> footprint(double x, double z, double forwardX, double forwardZ,
                                       double width, double length) {
      double norm = Math.hypot(forwardX, forwardZ);
      if (norm < EPSILON || width <= 0.0 || length <= 0.0) {
         throw new IllegalArgumentException("A footprint needs a direction and positive dimensions");
      }
      double fx = forwardX / norm * length * 0.5;
      double fz = forwardZ / norm * length * 0.5;
      double rx = forwardZ / norm * width * 0.5;
      double rz = -forwardX / norm * width * 0.5;
      return List.of(new Point(x - rx - fx, z - rz - fz), new Point(x + rx - fx, z + rz - fz),
         new Point(x + rx + fx, z + rz + fz), new Point(x - rx + fx, z - rz + fz));
   }

   public static List<Point> translate(List<Point> polygon, double x, double z) {
      List<Point> result = new ArrayList<>(polygon.size());
      for (Point point : polygon) {
         result.add(new Point(point.x + x, point.z + z));
      }
      return result;
   }

   public static Rect bounds(List<Point> polygon) {
      double x0 = Double.POSITIVE_INFINITY;
      double z0 = Double.POSITIVE_INFINITY;
      double x1 = Double.NEGATIVE_INFINITY;
      double z1 = Double.NEGATIVE_INFINITY;
      for (Point point : polygon) {
         x0 = Math.min(x0, point.x);
         z0 = Math.min(z0, point.z);
         x1 = Math.max(x1, point.x);
         z1 = Math.max(z1, point.z);
      }
      return new Rect(x0, z0, x1, z1);
   }

   /** Positive area for a counterclockwise polygon; relative coordinates avoid world-coordinate cancellation. */
   public static double area(List<Point> polygon) {
      if (polygon.size() < 3) {
         return 0.0;
      }
      Point origin = polygon.getFirst();
      double twiceArea = 0.0;
      for (int i = 1; i + 1 < polygon.size(); i++) {
         twiceArea += cross(origin, polygon.get(i), polygon.get(i + 1));
      }
      return twiceArea * 0.5;
   }

   /**
    * Convex polygon difference. Each edge emits the outside piece and passes only the inside
    * remainder to the next edge. The pieces cannot overlap and remain convex for fan triangulation.
    * Applying this repeatedly subtracts the UNION of overlapping footprints, without filling holes.
    */
   public static List<List<Point>> subtract(List<Point> subject, List<Point> cutter) {
      if (intersection(bounds(subject), bounds(cutter)) == null) {
         return List.of(subject);
      }
      List<List<Point>> result = new ArrayList<>(cutter.size());
      List<Point> remainder = subject;
      for (int i = 0; i < cutter.size() && !remainder.isEmpty(); i++) {
         Point a = cutter.get(i);
         Point b = cutter.get((i + 1) % cutter.size());
         List<Point> outside = clip(remainder, a, b, false);
         if (!outside.isEmpty()) {
            result.add(outside);
         }
         remainder = clip(remainder, a, b, true);
      }
      return result;
   }

   public static List<Point> intersect(List<Point> subject, List<Point> cutter) {
      List<Point> result = subject;
      for (int i = 0; i < cutter.size() && !result.isEmpty(); i++) {
         result = clip(result, cutter.get(i), cutter.get((i + 1) % cutter.size()), true);
      }
      return result;
   }

   private static List<Point> clip(List<Point> polygon, Point a, Point b, boolean inside) {
      if (polygon.isEmpty()) {
         return List.of();
      }
      List<Point> result = new ArrayList<>(polygon.size() + 1);
      Point previous = polygon.getLast();
      double previousDistance = signedDistance(a, b, previous);
      boolean previousKept = inside ? previousDistance >= 0.0 : previousDistance <= 0.0;
      for (Point current : polygon) {
         double distance = signedDistance(a, b, current);
         boolean kept = inside ? distance >= 0.0 : distance <= 0.0;
         if (kept != previousKept) {
            double t = previousDistance / (previousDistance - distance);
            append(result, new Point(previous.x + (current.x - previous.x) * t,
               previous.z + (current.z - previous.z) * t));
         }
         if (kept) {
            append(result, current);
         }
         previous = current;
         previousDistance = distance;
         previousKept = kept;
      }
      if (result.size() > 1 && same(result.getFirst(), result.getLast())) {
         result.removeLast();
      }
      return area(result) > EPSILON ? result : List.of();
   }

   private static double signedDistance(Point a, Point b, Point p) {
      double value = cross(a, b, p);
      return Math.abs(value) < EPSILON ? 0.0 : value;
   }

   private static double cross(Point a, Point b, Point p) {
      return (b.x - a.x) * (p.z - a.z) - (b.z - a.z) * (p.x - a.x);
   }

   private static void append(List<Point> points, Point point) {
      if (points.isEmpty() || !same(points.getLast(), point)) {
         points.add(point);
      }
   }

   private static boolean same(Point a, Point b) {
      return Math.abs(a.x - b.x) < EPSILON && Math.abs(a.z - b.z) < EPSILON;
   }

   public record Step(double x, double y, double z, double forwardX, double forwardZ, int side) {
   }

   /** Distance, rather than ticks or animation frames, controls individual alternating steps. */
   public static final class Stride {
      public static final double SPACING = 0.52;
      private double x;
      private double y;
      private double z;
      private double travelled;
      private boolean previousWalking;
      private int side = -1;
      private boolean contactSample;
      private boolean airborne;

      public void reset() {
         previousWalking = false;
         travelled = 0.0;
         side = -1;
         contactSample = false;
         airborne = false;
      }

      /**
       * At Minecraft.tick HEAD, native old coordinates must equal our preceding HEAD sample.
       * Teleports reset those native coordinates, breaking even a short otherwise plausible stride.
       */
      public List<Step> advance(double nextX, double nextY, double nextZ,
                                double oldX, double oldY, double oldZ, boolean walking) {
         if (Math.abs(oldX - x) > 1.0E-5 || Math.abs(oldY - y) > 1.0E-5 || Math.abs(oldZ - z) > 1.0E-5) {
            previousWalking = false;
         }
         return advance(nextX, nextY, nextZ, walking);
      }

      /**
       * Contact-aware HEAD sampling. grounded is eligible && player.onGround(), independent of
       * the jump key; walking is grounded && movement input. forwardX/Z supply the yaw direction
       * when the landing sample has no horizontal movement. A first or disconnected sample only
       * establishes a baseline: a subsequent connected airborne sample must precede a landing.
       * Landing steps share the current center and Y; side selects the foot just as for walking.
       */
      public List<Step> advance(double nextX, double nextY, double nextZ,
                                double oldX, double oldY, double oldZ,
                                boolean grounded, boolean walking, double forwardX, double forwardZ) {
         double dx = nextX - x;
         double dz = nextZ - z;
         double distance = Math.hypot(dx, dz);
         boolean connected = contactSample
            && Math.abs(oldX - x) <= 1.0E-5 && Math.abs(oldY - y) <= 1.0E-5
            && Math.abs(oldZ - z) <= 1.0E-5 && distance <= 1.25 && Math.abs(nextY - y) <= 0.625;
         boolean landing = connected && airborne && grounded;
         if (!connected) {
            previousWalking = false;
         }
         contactSample = true;
         airborne = connected && !grounded;
         List<Step> steps = advanceWalking(nextX, nextY, nextZ, grounded && walking);
         if (!landing) {
            return steps;
         }
         double norm = distance;
         if (norm < 1.0E-4) {
            dx = forwardX;
            dz = forwardZ;
            norm = Math.hypot(dx, dz);
         }
         // A degenerate caller direction still needs a usable footprint orientation.
         if (!(norm > EPSILON) || !Double.isFinite(norm)) {
            dx = 0.0;
            dz = 1.0;
            norm = 1.0;
         }
         return List.of(new Step(nextX, nextY, nextZ, dx / norm, dz / norm, -1),
            new Step(nextX, nextY, nextZ, dx / norm, dz / norm, 1));
      }

      public List<Step> advance(double nextX, double nextY, double nextZ, boolean walking) {
         contactSample = false;
         airborne = false;
         return advanceWalking(nextX, nextY, nextZ, walking);
      }

      private List<Step> advanceWalking(double nextX, double nextY, double nextZ, boolean walking) {
         double dx = nextX - x;
         double dz = nextZ - z;
         double distance = Math.hypot(dx, dz);
         double previousY = y;
         double previousX = x;
         double previousZ = z;
         x = nextX;
         y = nextY;
         z = nextZ;
         boolean connected = previousWalking && walking && distance <= 1.25
            && Math.abs(nextY - previousY) <= 0.625;
         previousWalking = walking;
         if (!connected) {
            travelled = 0.0;
            return List.of();
         }
         if (distance < 1.0E-4) {
            return List.of();
         }
         List<Step> steps = new ArrayList<>(2);
         double crossing = SPACING - travelled;
         while (crossing <= distance + EPSILON) {
            double t = Math.min(1.0, crossing / distance);
            steps.add(new Step(previousX + dx * t, previousY + (nextY - previousY) * t,
               previousZ + dz * t, dx / distance, dz / distance, side));
            side = -side;
            crossing += SPACING;
         }
         travelled = Math.max(0.0, distance - (crossing - SPACING));
         return steps;
      }
   }
}
