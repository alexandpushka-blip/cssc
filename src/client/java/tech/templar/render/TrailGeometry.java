package tech.templar.render;

import net.minecraft.world.phys.Vec3;
import tech.templar.render.TrailsRenderer.Mode;

/** Local-space procedural geometry. It can be checked without creating a graphics device. */
public final class TrailGeometry {
   private static final double TAU = Math.PI * 2.0;
   private static final int[][] RUNES = {
      {0, -9, 0, 9, 0, 7, 7, 2, 0, 1, 7, -4},
      {0, -9, 0, 9, 0, 2, -7, 8, 0, 2, 7, 8},
      {0, -8, -6, -2, -6, -2, 0, 6, 0, 6, 6, -2, 6, -2, 0, -8, -6, -2, -7, -9, 6, -2, 7, -9},
      {-5, -9, -5, 9, -5, 8, 6, 4, 6, 4, -5, 0, -5, 0, 6, -8},
      {-6, -8, 6, 8, -6, 8, 6, -8, 0, -9, 0, 9},
      {-7, 7, 6, 7, 6, 7, -5, -7, -5, -7, 7, -7, 0, -9, 0, 9}
   };
   private final Vec3[] hypercube = new Vec3[16];
   private Sink sink;
   private double time;
   private double seed;
   private double age;

   public interface Sink {
      void line(Vec3 a, Vec3 b, float thickness, float opacity);
      void face(Vec3 a, Vec3 b, Vec3 c, float opacity);
   }

   public void emit(Mode mode, double time, double seed, double age, Sink sink) {
      this.sink = sink;
      this.time = time + seed * 0.63;
      this.seed = seed;
      this.age = Math.clamp(age, 0.0, 1.0);
      try {
         switch (mode) {
            case TESSERACT -> this.tesseract();
            case MOBIUS -> this.mobius();
            case ATOM -> this.atom();
            case LOTUS -> this.lotus();
            case JELLYFISH -> this.jellyfish();
            case RUNES -> this.runes();
            case ECLIPSE -> this.eclipse();
            case TREFOIL -> this.trefoil();
            case FRACTAL -> this.fractal(new Vec3(0, 1, 0), new Vec3(-0.90, -0.56, 0), new Vec3(0.90, -0.56, 0), 3);
            case ORIGAMI -> this.origami();
            case PULSAR -> this.pulsar();
            case KALEIDOSCOPE -> this.kaleidoscope();
            default -> throw new IllegalArgumentException("Not a trail motif: " + mode);
         }
      } finally {
         this.sink = null;
      }
   }

   private void tesseract() {
      double a = this.time * 0.65;
      double b = this.time * 0.39;
      double c = this.time * 0.23;
      for (int vertex = 0; vertex < 16; vertex++) {
         double x = (vertex & 1) == 0 ? -0.58 : 0.58;
         double y = (vertex & 2) == 0 ? -0.58 : 0.58;
         double z = (vertex & 4) == 0 ? -0.58 : 0.58;
         double w = (vertex & 8) == 0 ? -0.58 : 0.58;
         double next = x * Math.cos(a) - w * Math.sin(a);
         w = x * Math.sin(a) + w * Math.cos(a);
         x = next;
         next = y * Math.cos(b) - w * Math.sin(b);
         w = y * Math.sin(b) + w * Math.cos(b);
         y = next;
         next = z * Math.cos(c) - w * Math.sin(c);
         w = z * Math.sin(c) + w * Math.cos(c);
         z = next;
         double projection = 2.6 / (2.6 - w * 0.75);
         this.hypercube[vertex] = rotate(new Vec3(x * projection, y * projection, z * projection), 0.25, this.time * 0.13, 0.1);
      }
      for (int vertex = 0; vertex < 16; vertex++) {
         for (int axis = 1; axis <= 8; axis <<= 1) {
            if ((vertex & axis) == 0) {
               this.line(this.hypercube[vertex], this.hypercube[vertex | axis], axis == 8 ? 0.017F : 0.024F, axis == 8 ? 0.48F : 0.90F);
            }
         }
      }
   }

   private void mobius() {
      Vec3 left = this.mobiusPoint(0.0, -0.24);
      Vec3 right = this.mobiusPoint(0.0, 0.24);
      for (int step = 1; step <= 40; step++) {
         double angle = step * TAU / 40.0;
         Vec3 nextLeft = this.mobiusPoint(angle, -0.24);
         Vec3 nextRight = this.mobiusPoint(angle, 0.24);
         this.quad(left, right, nextRight, nextLeft, 0.18F + 0.05F * (float)Math.sin(angle + this.time));
         this.line(left, nextLeft, 0.024F, 0.85F);
         this.line(right, nextRight, 0.024F, 0.85F);
         left = nextLeft;
         right = nextRight;
      }
   }

   private Vec3 mobiusPoint(double angle, double side) {
      double radius = 0.70 + side * Math.cos(angle * 0.5);
      return rotate(new Vec3(radius * Math.cos(angle), radius * Math.sin(angle), side * Math.sin(angle * 0.5)),
         0.35 + Math.sin(this.time * 0.3) * 0.2, this.time * 0.24, this.time * 0.16);
   }

   private void atom() {
      for (int orbit = 0; orbit < 3; orbit++) {
         Vec3 previous = this.orbitPoint(orbit, 0.0);
         for (int step = 1; step <= 28; step++) {
            Vec3 next = this.orbitPoint(orbit, step * TAU / 28.0);
            this.line(previous, next, 0.018F, 0.67F);
            previous = next;
         }
         this.octahedron(this.orbitPoint(orbit, this.time * 1.8 + orbit * TAU / 3.0), 0.075, 0.90F);
      }
      this.octahedron(Vec3.ZERO, 0.15 + Math.sin(this.time * 3.0) * 0.015, 0.85F);
   }

   private Vec3 orbitPoint(int orbit, double angle) {
      Vec3 point = new Vec3(Math.cos(angle) * 0.94, Math.sin(angle) * 0.66, 0.0);
      return rotate(point, 0.35 + orbit * 0.55, orbit * Math.PI / 3.0, this.time * 0.12 + orbit * Math.PI / 3.0);
   }

   private void octahedron(Vec3 center, double size, float opacity) {
      Vec3 top = center.add(0, size, 0);
      Vec3 bottom = center.add(0, -size, 0);
      for (int side = 0; side < 4; side++) {
         double a = side * Math.PI * 0.5 + this.time * 0.3;
         double b = a + Math.PI * 0.5;
         Vec3 left = center.add(Math.cos(a) * size, 0, Math.sin(a) * size);
         Vec3 right = center.add(Math.cos(b) * size, 0, Math.sin(b) * size);
         this.face(top, left, right, opacity * 0.55F);
         this.face(bottom, right, left, opacity * 0.30F);
         this.line(top, left, 0.019F, opacity);
         this.line(bottom, left, 0.019F, opacity);
         this.line(left, right, 0.019F, opacity);
      }
   }

   private void lotus() {
      double opening = 0.65 + 0.25 * Math.sin(this.time * 0.7) + this.age * 0.15;
      for (int petal = 0; petal < 6; petal++) {
         double angle = petal * TAU / 6.0 + this.time * 0.12;
         Vec3 left = this.lotusPoint(angle, 0, -1, opening);
         Vec3 right = left;
         for (int step = 1; step <= 9; step++) {
            double t = step / 9.0;
            Vec3 nextLeft = this.lotusPoint(angle, t, -1, opening);
            Vec3 nextRight = this.lotusPoint(angle, t, 1, opening);
            this.quad(left, right, nextRight, nextLeft, 0.15F);
            this.line(left, nextLeft, 0.020F, 0.82F);
            this.line(right, nextRight, 0.020F, 0.82F);
            left = nextLeft;
            right = nextRight;
         }
      }
   }

   private Vec3 lotusPoint(double angle, double t, double side, double opening) {
      double radial = t * opening;
      double spread = Math.sin(t * Math.PI) * 0.25 * side;
      double x = Math.cos(angle) * radial - Math.sin(angle) * spread;
      double y = Math.sin(angle) * radial + Math.cos(angle) * spread;
      double z = Math.sin(t * Math.PI) * (0.30 + (1.0 - opening) * 0.5) - t * 0.12;
      return rotate(new Vec3(x, y, z), 0.22, Math.sin(this.time * 0.3) * 0.3, 0.0);
   }

   private void jellyfish() {
      for (int ring = 0; ring < 3; ring++) {
         double upper = ring * Math.PI / 6.0;
         double lower = (ring + 1) * Math.PI / 6.0;
         for (int side = 0; side < 18; side++) {
            double a = side * TAU / 18.0;
            double b = (side + 1) * TAU / 18.0;
            Vec3 p1 = this.bellPoint(upper, a);
            Vec3 p2 = this.bellPoint(upper, b);
            Vec3 p3 = this.bellPoint(lower, b);
            Vec3 p4 = this.bellPoint(lower, a);
            this.quad(p1, p2, p3, p4, ring == 0 ? 0.18F : 0.10F);
            if (side % 3 == 0) {
               this.line(p1, p4, 0.015F, 0.42F);
            }
            if (ring == 2) {
               this.line(p4, p3, 0.025F, 0.85F);
            }
         }
      }
      for (int tentacle = 0; tentacle < 5; tentacle++) {
         double angle = tentacle * TAU / 5.0;
         Vec3 previous = this.tentaclePoint(angle, 0.0);
         for (int step = 1; step <= 14; step++) {
            Vec3 next = this.tentaclePoint(angle, step / 14.0);
            this.line(previous, next, 0.020F - step * 0.00065F, 0.78F - step * 0.025F);
            previous = next;
         }
      }
   }

   private Vec3 bellPoint(double theta, double angle) {
      double pulse = 0.82 + 0.12 * Math.sin(this.time * 1.8);
      double radius = Math.sin(theta) * pulse * 0.65;
      return new Vec3(Math.cos(angle) * radius, 0.20 + Math.cos(theta) * 0.55, Math.sin(angle) * radius);
   }

   private Vec3 tentaclePoint(double angle, double t) {
      double radius = (0.82 + 0.12 * Math.sin(this.time * 1.8)) * 0.58;
      double wave = Math.sin(t * 5.0 - this.time * 2.0 + angle) * t * 0.20;
      return new Vec3(Math.cos(angle) * radius + wave, 0.20 - t * (0.90 + 0.18 * Math.sin(angle + 1.0)),
         Math.sin(angle) * radius + Math.cos(t * 4.5 - this.time * 1.6 + angle) * t * 0.17);
   }

   private void runes() {
      int[] strokes = RUNES[Math.floorMod((long)this.seed, RUNES.length)];
      double rotation = Math.sin(this.time * 0.4) * 0.09;
      float pulse = 0.80F + 0.15F * (float)Math.sin(this.time * 1.5);
      for (int i = 0; i < strokes.length; i += 4) {
         Vec3 a = rotate(new Vec3(strokes[i] / 10.0, strokes[i + 1] / 10.0, 0), 0.10, rotation, 0);
         Vec3 b = rotate(new Vec3(strokes[i + 2] / 10.0, strokes[i + 3] / 10.0, 0), 0.10, rotation, 0);
         this.line(a, b, 0.033F, pulse);
      }
   }

   private void eclipse() {
      double offset = 0.5;
      double innerRadius = 0.85;
      double intersection = (1.0 - innerRadius * innerRadius + offset * offset) / (2.0 * offset);
      double outerStart = Math.acos(intersection);
      double innerStart = Math.acos((intersection - offset) / innerRadius);
      Vec3 outer = this.moonPoint(outerStart, 1.0, 0.0);
      Vec3 inner = outer;
      for (int step = 1; step <= 36; step++) {
         double t = step / 36.0;
         Vec3 nextOuter = this.moonPoint(outerStart + (TAU - 2 * outerStart) * t, 1.0, 0.0);
         Vec3 nextInner = this.moonPoint(innerStart + (TAU - 2 * innerStart) * t, innerRadius, offset);
         this.quad(outer, inner, nextInner, nextOuter, 0.24F);
         this.line(outer, nextOuter, 0.026F, 0.88F);
         this.line(inner, nextInner, 0.018F, 0.60F);
         outer = nextOuter;
         inner = nextInner;
      }
   }

   private Vec3 moonPoint(double angle, double radius, double offset) {
      return rotate(new Vec3(Math.cos(angle) * radius + offset, Math.sin(angle) * radius, 0),
         0.08, Math.sin(this.time * 0.2) * 0.18, this.time * 0.13);
   }

   private void trefoil() {
      Vec3 previous = this.knotPoint(0.0);
      for (int step = 1; step <= 80; step++) {
         Vec3 next = this.knotPoint(step * TAU / 80.0);
         this.line(previous, next, 0.040F, 0.90F);
         previous = next;
      }
   }

   private Vec3 knotPoint(double angle) {
      Vec3 point = new Vec3((Math.sin(angle) + 2 * Math.sin(2 * angle)) / 3.0,
         (Math.cos(angle) - 2 * Math.cos(2 * angle)) / 3.0, -Math.sin(3 * angle) / 3.0);
      return rotate(point, this.time * 0.16, 0.35 + this.time * 0.22, this.time * 0.12);
   }

   private void fractal(Vec3 a, Vec3 b, Vec3 c, int depth) {
      if (depth == 0) {
         a = rotate(a, 0.1, Math.sin(this.time * 0.4) * 0.4, this.time * 0.10);
         b = rotate(b, 0.1, Math.sin(this.time * 0.4) * 0.4, this.time * 0.10);
         c = rotate(c, 0.1, Math.sin(this.time * 0.4) * 0.4, this.time * 0.10);
         this.line(a, b, 0.017F, 0.80F);
         this.line(b, c, 0.017F, 0.80F);
         this.line(c, a, 0.017F, 0.80F);
         this.face(a, b, c, 0.08F);
         return;
      }
      Vec3 ab = a.lerp(b, 0.5);
      Vec3 ac = a.lerp(c, 0.5);
      Vec3 bc = b.lerp(c, 0.5);
      this.fractal(a, ab, ac, depth - 1);
      this.fractal(ab, b, bc, depth - 1);
      this.fractal(ac, bc, c, depth - 1);
   }

   private void origami() {
      double flap = Math.sin(this.time * 2.5) * 0.5;
      Vec3 beak = new Vec3(0, 0.60, 0.18);
      Vec3 chest = new Vec3(0, 0.12, -0.10);
      Vec3 tail = new Vec3(0, -0.65, 0.05);
      Vec3 left = new Vec3(-1.0, 0.10 + flap * 0.25, flap);
      Vec3 right = new Vec3(1.0, 0.10 + flap * 0.25, flap);
      Vec3 leftFold = new Vec3(-0.30, -0.13, 0.10);
      Vec3 rightFold = new Vec3(0.30, -0.13, 0.10);
      Vec3 leftTail = new Vec3(-0.25, -0.80, 0.10);
      Vec3 rightTail = new Vec3(0.25, -0.80, 0.10);
      this.face(beak, chest, leftFold, 0.27F);
      this.face(beak, rightFold, chest, 0.18F);
      this.face(chest, left, leftFold, 0.28F);
      this.face(chest, rightFold, right, 0.16F);
      this.face(chest, leftFold, tail, 0.20F);
      this.face(chest, tail, rightFold, 0.12F);
      this.face(leftFold, leftTail, tail, 0.18F);
      this.face(rightFold, tail, rightTail, 0.12F);
      this.line(beak, chest, 0.022F, 0.9F);
      this.line(beak, leftFold, 0.019F, 0.75F);
      this.line(beak, rightFold, 0.019F, 0.75F);
      this.line(chest, left, 0.024F, 0.85F);
      this.line(left, leftFold, 0.021F, 0.85F);
      this.line(chest, right, 0.024F, 0.85F);
      this.line(right, rightFold, 0.021F, 0.85F);
      this.line(leftFold, leftTail, 0.018F, 0.7F);
      this.line(leftTail, tail, 0.018F, 0.7F);
      this.line(rightFold, rightTail, 0.018F, 0.7F);
      this.line(rightTail, tail, 0.018F, 0.7F);
   }

   private void pulsar() {
      Vec3 previous = this.pulsarPoint(0.0);
      for (int step = 1; step <= 80; step++) {
         Vec3 next = this.pulsarPoint(step * TAU / 80.0);
         this.face(Vec3.ZERO, previous, next, 0.14F);
         this.line(previous, next, 0.023F, 0.83F);
         previous = next;
      }
   }

   private Vec3 pulsarPoint(double angle) {
      double pulse = 0.86 + 0.12 * Math.sin(this.time * 3.0);
      double radius = (0.30 + Math.pow(Math.abs(Math.cos(angle * 5.0)), 7.0) * 0.72) * pulse;
      return rotate(new Vec3(Math.cos(angle) * radius, Math.sin(angle) * radius, Math.sin(angle * 3.0 + this.time) * 0.10),
         0.1, 0.2, this.time * 0.18);
   }

   private void kaleidoscope() {
      for (int layer = 0; layer < 2; layer++) {
         for (int shard = 0; shard < 6; shard++) {
            double rotation = this.time * (layer == 0 ? 0.22 : -0.17) + layer * Math.PI / 6.0;
            double angle = shard * TAU / 6.0 + rotation;
            double expansion = 0.85 + Math.sin(this.time * 0.8 + layer * Math.PI) * 0.12;
            Vec3 inner = polar(angle, 0.20, layer * 0.14 - 0.07);
            Vec3 left = polar(angle - 0.24, 0.55 * expansion, layer * 0.14 - 0.07);
            Vec3 outer = polar(angle, 1.02 * expansion, layer * 0.14 - 0.07);
            Vec3 right = polar(angle + 0.24, 0.55 * expansion, layer * 0.14 - 0.07);
            this.quad(inner, left, outer, right, layer == 0 ? 0.21F : 0.12F);
            this.line(inner, left, 0.019F, 0.73F);
            this.line(left, outer, 0.021F, 0.85F);
            this.line(outer, right, 0.021F, 0.85F);
            this.line(right, inner, 0.019F, 0.73F);
         }
      }
   }

   private static Vec3 polar(double angle, double radius, double z) {
      return new Vec3(Math.cos(angle) * radius, Math.sin(angle) * radius, z);
   }

   private static Vec3 rotate(Vec3 point, double x, double y, double z) {
      double py = point.y * Math.cos(x) - point.z * Math.sin(x);
      double pz = point.y * Math.sin(x) + point.z * Math.cos(x);
      double px = point.x * Math.cos(y) + pz * Math.sin(y);
      pz = -point.x * Math.sin(y) + pz * Math.cos(y);
      return new Vec3(px * Math.cos(z) - py * Math.sin(z), px * Math.sin(z) + py * Math.cos(z), pz);
   }

   private void line(Vec3 a, Vec3 b, float thickness, float opacity) {
      if (a.distanceToSqr(b) > 1.0E-12) {
         this.sink.line(a, b, thickness, opacity);
      }
   }

   private void face(Vec3 a, Vec3 b, Vec3 c, float opacity) {
      if (b.subtract(a).cross(c.subtract(a)).lengthSqr() > 1.0E-14) {
         this.sink.face(a, b, c, opacity);
      }
   }

   private void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float opacity) {
      this.face(a, b, c, opacity);
      this.face(a, c, d, opacity);
   }
}
