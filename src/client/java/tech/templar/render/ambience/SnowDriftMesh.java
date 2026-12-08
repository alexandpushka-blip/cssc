package tech.templar.render.ambience;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.TreeSet;
import tech.templar.render.ambience.SnowGeometry.Point;
import tech.templar.render.ambience.SnowGeometry.Rect;

/** Rounded, smoothly shaded snow pillows with a continuous low-frequency drift field. */
public final class SnowDriftMesh {
   public static final int NORTH = 1, EAST = 2, SOUTH = 4, WEST = 8;
   private static final Rect UNIT = new Rect(0, 0, 1, 1);
   private static final double EPS = 1.0E-8;
   private SnowDriftMesh() { }

   @FunctionalInterface public interface Vertex { void put(double x, double y, double z); }
   @FunctionalInterface public interface LitVertex {
      void put(double x, double y, double z, double nx, double ny, double nz);
   }

   public static double thickness(double x, double z, int compaction, double amount) {
      double coarse = coarseHeight(x, z);
      double fx = x - Math.floor(x), fz = z - Math.floor(z);
      // Small rounded hummocks blend into the shared block boundaries with zero added slope.
      double envelope = Math.pow(Math.sin(Math.PI * fx) * Math.sin(Math.PI * fz), 2.0);
      double hummock = hummock(x, z) * envelope;
      return 0.0025 + (coarse + hummock) * amount * (1.0 - compaction / (double)SnowCover.MAX_COMPACTION);
   }

   private static double coarseHeight(double x, double z) {
      double ix = Math.floor(x), iz = Math.floor(z), fx = x - ix, fz = z - iz;
      return mix(mix(drift(ix, iz), drift(ix + 1, iz), fx), mix(drift(ix, iz + 1), drift(ix + 1, iz + 1), fx), fz);
   }

   private static double drift(double x, double z) {
      return 0.085 + noise(x * 0.16, z * 0.16) * 0.08 + noise(x * 0.43 + 17.0, z * 0.43) * 0.025;
   }

   private static double hummock(double x, double z) {
      return (noise(x * 0.81 + 31.0, z * 0.81 - 17.0) - 0.27) * 0.07;
   }

   public static void emit(List<Point> polygon, double base, int x, int z, int depth,
                           double amount, boolean detail, int hiddenEdges, Vertex output) {
      emitRounded(polygon, UNIT, base, x, z, depth, amount, detail, hiddenEdges,
         (px, py, pz, nx, ny, nz) -> output.put(px, py, pz));
   }

   public static void emitRounded(List<Point> polygon, Rect support, double base, int worldX, int worldZ,
                                  int depth, double amount, boolean detail, int hiddenEdges, LitVertex output) {
      if (polygon.size() < 3 || depth >= SnowCover.MAX_COMPACTION || amount <= 0.0) return;
      Shape shape = new Shape(support, base, worldX, worldZ, depth, amount, hiddenEdges, output);
      // One shared grid avoids gaps where curved shoulders meet the subdivided top.
      List<Double> xs = coordinates(support.minX(), support.maxX(), shape.rx, (hiddenEdges & WEST) == 0, (hiddenEdges & EAST) == 0, detail);
      List<Double> zs = coordinates(support.minZ(), support.maxZ(), shape.rz, (hiddenEdges & NORTH) == 0, (hiddenEdges & SOUTH) == 0, detail);
      for (int z = 0; z + 1 < zs.size(); z++) for (int x = 0; x + 1 < xs.size(); x++) {
         Rect cell = new Rect(xs.get(x), zs.get(z), xs.get(x + 1), zs.get(z + 1));
         shape.fan(SnowGeometry.intersect(polygon, cell.polygon()));
      }
      for (int i = 0; i < polygon.size(); i++) {
         Point a = polygon.get(i), b = polygon.get((i + 1) % polygon.size());
         int edge = edge(a, b, support);
         if ((edge & hiddenEdges) != 0) continue;
         double length = Math.hypot(b.x() - a.x(), b.z() - a.z());
         if (length < EPS) continue;
         double nx = (b.z() - a.z()) / length, nz = -(b.x() - a.x()) / length;
         TreeSet<Double> cuts = new TreeSet<>(); cuts.add(0.0); cuts.add(1.0);
         if (Math.abs(b.x() - a.x()) > EPS) for (double px : xs) {
            double t = (px - a.x()) / (b.x() - a.x()); if (t > EPS && t < 1 - EPS) cuts.add(t);
         }
         if (Math.abs(b.z() - a.z()) > EPS) for (double pz : zs) {
            double t = (pz - a.z()) / (b.z() - a.z()); if (t > EPS && t < 1 - EPS) cuts.add(t);
         }
         List<Double> segments = new ArrayList<>(cuts);
         for (int j = 0; j + 1 < segments.size(); j++) {
            double ax = mix(a.x(), b.x(), segments.get(j)), az = mix(a.z(), b.z(), segments.get(j));
            double bx = mix(a.x(), b.x(), segments.get(j + 1)), bz = mix(a.z(), b.z(), segments.get(j + 1));
            double ay = shape.height(ax, az), by = shape.height(bx, bz), floor = base + 0.0001;
            output.put(ax, ay, az, nx, 0, nz); output.put(ax, floor, az, nx, 0, nz); output.put(bx, floor, bz, nx, 0, nz);
            output.put(ax, ay, az, nx, 0, nz); output.put(bx, floor, bz, nx, 0, nz); output.put(bx, by, bz, nx, 0, nz);
         }
      }
   }

   private static List<Double> coordinates(double min, double max, double radius, boolean lower, boolean upper, boolean detail) {
      TreeSet<Double> values = new TreeSet<>(); values.add(min); values.add(max);
      if (detail) for (int i = 1; i < 4; i++) {
         double value = i * 0.25;
         if (value > min + EPS && value < max - EPS) values.add(value);
      }
      int rings = detail ? 4 : 1;
      for (int i = 1; i <= rings; i++) {
         if (lower) values.add(min + radius * i / rings);
         if (upper) values.add(max - radius * i / rings);
      }
      return new ArrayList<>(values);
   }

   private static int edge(Point a, Point b, Rect r) {
      return Math.abs(a.z() - r.minZ()) < EPS && Math.abs(b.z() - r.minZ()) < EPS ? NORTH
         : Math.abs(a.x() - r.maxX()) < EPS && Math.abs(b.x() - r.maxX()) < EPS ? EAST
         : Math.abs(a.z() - r.maxZ()) < EPS && Math.abs(b.z() - r.maxZ()) < EPS ? SOUTH
         : Math.abs(a.x() - r.minX()) < EPS && Math.abs(b.x() - r.minX()) < EPS ? WEST : 0;
   }

   private static final class Shape {
      final Rect support;
      final double base, amount, rx, rz;
      final double h00, h10, h01, h11;
      final int x, z, depth, hidden;
      final LitVertex output;
      final Map<Point, Sample> samples = new HashMap<>();
      Shape(Rect support, double base, int x, int z, int depth, double amount, int hidden, LitVertex output) {
         this.support = support; this.base = base; this.x = x; this.z = z;
         this.depth = depth; this.amount = amount; this.hidden = hidden; this.output = output;
         this.rx = Math.min(0.16, (support.maxX() - support.minX()) * 0.44);
         this.rz = Math.min(0.16, (support.maxZ() - support.minZ()) * 0.44);
         this.h00 = drift(x, z); this.h10 = drift(x + 1, z);
         this.h01 = drift(x, z + 1); this.h11 = drift(x + 1, z + 1);
      }

      double height(double px, double pz) {
         double qx = 1.0, qz = 1.0;
         if ((hidden & WEST) == 0) qx = Math.min(qx, (px - support.minX()) / rx);
         if ((hidden & EAST) == 0) qx = Math.min(qx, (support.maxX() - px) / rx);
         if ((hidden & NORTH) == 0) qz = Math.min(qz, (pz - support.minZ()) / rz);
         if ((hidden & SOUTH) == 0) qz = Math.min(qz, (support.maxZ() - pz) / rz);
         qx = Math.clamp(qx, 0.0, 1.0); qz = Math.clamp(qz, 0.0, 1.0);
         double roundX = Math.sqrt(qx * (2.0 - qx)), roundZ = Math.sqrt(qz * (2.0 - qz));
         double envelope = Math.sin(Math.PI * px) * Math.sin(Math.PI * pz);
         double coarse = mix(mix(h00, h10, px), mix(h01, h11, px), pz);
         double snow = (coarse + hummock(x + px, z + pz) * envelope * envelope)
            * amount * (1.0 - depth / (double)SnowCover.MAX_COMPACTION);
         return base + 0.0025 + snow * roundX * roundZ;
      }

      Sample sample(Point p) {
         return samples.computeIfAbsent(p, point -> {
            double epsilon = 0.004;
            double nx = height(point.x() - epsilon, point.z()) - height(point.x() + epsilon, point.z());
            double nz = height(point.x(), point.z() - epsilon) - height(point.x(), point.z() + epsilon);
            double ny = epsilon * 2;
            double length = Math.sqrt(nx * nx + ny * ny + nz * nz);
            return new Sample(height(point.x(), point.z()), nx / length, ny / length, nz / length);
         });
      }

      void vertex(Point p) {
         Sample s = sample(p);
         output.put(p.x(), s.y, p.z(), s.nx, s.ny, s.nz);
      }

      void fan(List<Point> part) {
         for (int i = 1; i + 1 < part.size(); i++) {
            Point a = part.getFirst(), b = part.get(i + 1), c = part.get(i);
            double area = (b.x() - a.x()) * (c.z() - a.z()) - (b.z() - a.z()) * (c.x() - a.x());
            if (Math.abs(area) < 1.0E-12) continue;
            vertex(a); vertex(b); vertex(c);
         }
      }
   }

   private record Sample(double y, double nx, double ny, double nz) { }
   private static double mix(double a, double b, double t) { return a + (b - a) * t; }
   private static double noise(double x, double z) {
      long ix = (long)Math.floor(x), iz = (long)Math.floor(z);
      double fx = x - ix, fz = z - iz;
      fx = fx * fx * fx * (fx * (fx * 6 - 15) + 10);
      fz = fz * fz * fz * (fz * (fz * 6 - 15) + 10);
      return mix(mix(hash(ix, iz), hash(ix + 1, iz), fx), mix(hash(ix, iz + 1), hash(ix + 1, iz + 1), fx), fz);
   }
   private static double hash(long x, long z) {
      long value = x * 0x632BE59BD9B4E019L ^ z * 0x9E3779B97F4A7C15L;
      value = (value ^ value >>> 30) * 0xBF58476D1CE4E5B9L;
      value = (value ^ value >>> 27) * 0x94D049BB133111EBL;
      return ((value ^ value >>> 31) >>> 11) * 0x1.0p-53;
   }
}
