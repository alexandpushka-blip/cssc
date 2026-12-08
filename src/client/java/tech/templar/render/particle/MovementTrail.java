package tech.templar.render.particle;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** A bounded, distance-sampled world-space path. Time is measured in client ticks. */
public final class MovementTrail {
   public static final int MAX_POINTS = 512;
   public static final double TELEPORT_DISTANCE = 8.0;
   private final ArrayList<Point> points = new ArrayList<>();
   private final ArrayList<Point> renderPoints = new ArrayList<>(MAX_POINTS + 1);
   private Vec3 lastPosition;
   private Vec3 lastSide = new Vec3(1.0, 0.0, 0.0);
   private double distance;

   public List<Point> points() {
      return this.points;
   }

   public double distance() {
      return this.distance;
   }

   /** Returns true after a discontinuity so dependent particle effects can reset too. */
   public boolean sample(Vec3 position, float height, long tick, float lifetime, float length, float density) {
      if (!Double.isFinite(position.x) || !Double.isFinite(position.y) || !Double.isFinite(position.z)) {
         this.clear();
         return true;
      }
      boolean discontinuity = this.lastPosition != null && this.lastPosition.distanceToSqr(position) >= TELEPORT_DISTANCE * TELEPORT_DISTANCE;
      if (discontinuity) {
         this.clear();
      }
      this.trim(tick, lifetime, length);
      if (this.lastPosition == null) {
         this.lastPosition = position;
         return discontinuity;
      }
      Vec3 movement = position.subtract(this.lastPosition);
      double moved = movement.length();
      if (moved > 0.025) {
         double horizontal = movement.horizontalDistance();
         Vec3 side = horizontal > 1.0E-5 ? new Vec3(-movement.z / horizontal, 0.0, movement.x / horizontal) : this.lastSide;
         // Keep the frame's handedness stable through tight turns and vertical flight.
         if (side.dot(this.lastSide) < 0.0) {
            side = side.scale(-1.0);
         }
         if (this.points.isEmpty()) {
            this.points.add(new Point(this.lastPosition, side, tick - 1.0, this.distance, height));
         }
         int steps = Math.clamp((int)Math.ceil(moved / (0.12 / Math.clamp(density, 0.5F, 2.0F))), 1, 64);
         for (int i = 1; i <= steps; i++) {
            double t = i / (double)steps;
            Vec3 normal = this.lastSide.lerp(side, t).normalize();
            this.points.add(new Point(this.lastPosition.lerp(position, t), normal, tick - 1.0 + t,
               this.distance + moved * t, height));
         }
         this.lastSide = side;
         this.distance += moved;
         this.lastPosition = position;
         this.trim(tick, lifetime, length);
      }
      return discontinuity;
   }

   /** Builds a render-only path ending at the interpolated player position without mutating tick samples. */
   public List<Point> renderPoints(Vec3 position, float height, double now, float lifetime, float length) {
      this.renderPoints.clear();
      if (this.points.isEmpty() || !Double.isFinite(position.x) || !Double.isFinite(position.y) || !Double.isFinite(position.z)) {
         return this.renderPoints;
      }

      double cutoff = now - Math.clamp(lifetime, 10.0F, 100.0F);
      double start = this.distance - Math.clamp(length, 2.0F, 40.0F);
      Point previous = null;
      for (Point point : this.points) {
         if (point.born() > now) {
            if (previous != null && point.born() > previous.born()) {
               Point interpolated = previous.lerp(point, Math.clamp((now - previous.born()) / (point.born() - previous.born()), 0.0, 1.0));
               if (interpolated.born() >= cutoff && interpolated.distance() >= start) {
                  this.renderPoints.add(interpolated);
               }
            }
            break;
         }
         if (point.born() >= cutoff && point.distance() >= start) {
            this.renderPoints.add(point);
         }
         previous = point;
      }

      if (!this.renderPoints.isEmpty()) {
         Point anchor = this.renderPoints.getLast();
         double headDistance = anchor.distance() + anchor.position().distanceTo(position);
         if (anchor.position().distanceToSqr(position) > 1.0E-8 || now > anchor.born()) {
            this.renderPoints.add(new Point(position, anchor.side(), now, headDistance, height));
         }
      }
      return this.renderPoints;
   }

   private void trim(double tick, float lifetime, float length) {
      double cutoff = tick - Math.clamp(lifetime, 0.5F, 5.0F) * 20.0;
      double start = this.distance - Math.clamp(length, 2.0F, 40.0F);
      int expired = 0;
      while (expired < this.points.size()) {
         Point point = this.points.get(expired);
         if (point.born() >= cutoff && point.distance() >= start) {
            break;
         }
         expired++;
      }
      int remove = Math.max(expired, this.points.size() - MAX_POINTS);
      if (remove > 0) {
         this.points.subList(0, remove).clear();
      }
   }

   public void clear() {
      this.points.clear();
      this.renderPoints.clear();
      this.lastPosition = null;
      this.lastSide = new Vec3(1.0, 0.0, 0.0);
      this.distance = 0.0;
   }

   public record Point(Vec3 position, Vec3 side, double born, double distance, float height) {
      public Point lerp(Point other, double t) {
         return new Point(this.position.lerp(other.position, t), this.side.lerp(other.side, t).normalize(),
            this.born + (other.born - this.born) * t, this.distance + (other.distance - this.distance) * t,
            (float)(this.height + (other.height - this.height) * t));
      }
   }
}
