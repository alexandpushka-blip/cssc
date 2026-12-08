package tech.templar.world;

import java.util.Random;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Reaction timing and local-space aim-point smoothing, without adding movement lag. */
public final class BuilderAimControl {
   private final Random random = new Random();
   private Object target;
   private Object pointTarget;
   private Object randomAimTarget;
   private Object motionTarget;
   private long readyNanos;
   private long lastPointNanos;
   private long nextPointVariationNanos;
   private long nextRandomAimNanos;
   private long lastMotionNanos;
   private boolean reactionEnabled;
   private Vec3 pointOffset;
   private Vec3 randomPointOffset;
   private Vec3 randomAimFractions;
   private Vec3 filteredMotion;

   public boolean ready(Object target, boolean reaction, float minimumMillis, float maximumMillis) {
      if (this.target != target || this.reactionEnabled != reaction) {
         if (this.target != target) {
            this.pointOffset = null;
            this.lastPointNanos = 0L;
         }
         this.target = target;
         this.reactionEnabled = reaction;
         float first = bounded(minimumMillis, 0.0F, 500.0F, 80.0F);
         float second = bounded(maximumMillis, 0.0F, 500.0F, 160.0F);
         double delay = reaction ? Math.min(first, second) + Math.abs(first - second) * this.random.nextDouble() : 0.0;
         this.readyNanos = System.nanoTime() + (long)(delay * 1_000_000.0);
      }
      return !reaction || System.nanoTime() >= this.readyNanos;
   }

   public Vec3 smoothPoint(Vec3 position, Vec3 point, AABB box, boolean enabled, float smoothness) {
      long now = System.nanoTime();
      double seconds = this.lastPointNanos == 0L ? 0.0
         : Math.clamp((now - this.lastPointNanos) / 1_000_000_000.0, 0.0, 0.1);
      this.lastPointNanos = now;
      Vec3 desired = point.subtract(position);
      if (!enabled || this.pointOffset == null) {
         this.pointOffset = desired;
      } else {
         double response = -Math.expm1(-seconds / bounded(smoothness, 0.02F, 0.5F, 0.1F));
         this.pointOffset = this.pointOffset.lerp(desired, response);
      }
      Vec3 result = position.add(this.pointOffset);
      result = new Vec3(Math.clamp(result.x, box.minX, box.maxX),
         Math.clamp(result.y, box.minY, box.maxY), Math.clamp(result.z, box.minZ, box.maxZ));
      this.pointOffset = result.subtract(position);
      return result;
   }

   public Vec3 varyPoint(Object target, Vec3 point, AABB box, boolean enabled, float strengthPercent, float intervalMillis) {
      long now = System.nanoTime();
      if (this.pointTarget != target) {
         this.pointTarget = target;
         this.randomPointOffset = null;
         this.nextPointVariationNanos = 0L;
      }

      if (!enabled) {
         this.randomPointOffset = Vec3.ZERO;
         this.nextPointVariationNanos = 0L;
         return point;
      }

      if (this.randomPointOffset == null || now >= this.nextPointVariationNanos) {
         double strength = bounded(strengthPercent, 0.0F, 100.0F, 25.0F) / 100.0;
         double halfWidth = box.getXsize() * 0.5 * strength;
         double halfHeight = box.getYsize() * 0.5 * strength;
         double halfDepth = box.getZsize() * 0.5 * strength;
         this.randomPointOffset = new Vec3(
            this.sampleOffset(halfWidth),
            this.sampleOffset(halfHeight),
            this.sampleOffset(halfDepth)
         );
         double interval = bounded(intervalMillis, 100.0F, 2000.0F, 450.0F);
         this.nextPointVariationNanos = now + (long)(interval * 1_000_000.0);
      }

      Vec3 varied = point.add(this.randomPointOffset);
      return new Vec3(
         Math.clamp(varied.x, box.minX, box.maxX),
         Math.clamp(varied.y, box.minY, box.maxY),
         Math.clamp(varied.z, box.minZ, box.maxZ)
      );
   }

   /** Picks a stable random point in a target box and resamples only after the configured interval. */
   public Vec3 randomPoint(Object target, AABB box, float insetPercent, float intervalMillis) {
      long now = System.nanoTime();
      if (this.randomAimTarget != target) {
         this.randomAimTarget = target;
         this.randomAimFractions = null;
         this.nextRandomAimNanos = 0L;
      }
      if (this.randomAimFractions == null || now >= this.nextRandomAimNanos) {
         double inset = bounded(insetPercent, 0.0F, 40.0F, 8.0F) / 100.0;
         double range = 1.0 - inset * 2.0;
         this.randomAimFractions = new Vec3(
            inset + this.random.nextDouble() * range,
            inset + this.random.nextDouble() * range,
            inset + this.random.nextDouble() * range);
         float interval = bounded(intervalMillis, 100.0F, 3000.0F, 500.0F);
         this.nextRandomAimNanos = now + (long)(interval * 1_000_000.0);
      }
      return new Vec3(
         box.minX + box.getXsize() * this.randomAimFractions.x,
         box.minY + box.getYsize() * this.randomAimFractions.y,
         box.minZ + box.getZsize() * this.randomAimFractions.z);
   }

   /** Filters entity velocity in real time; zero smoothing returns the native velocity unchanged. */
   public Vec3 smoothMovement(Object target, Vec3 movement, float smoothness) {
      long now = System.nanoTime();
      if (this.motionTarget != target || this.filteredMotion == null) {
         this.motionTarget = target;
         this.filteredMotion = movement;
         this.lastMotionNanos = now;
         return movement;
      }
      double seconds = Math.clamp((now - this.lastMotionNanos) / 1_000_000_000.0, 0.0, 0.1);
      this.lastMotionNanos = now;
      if (smoothness <= 0.001F) {
         this.filteredMotion = movement;
      } else {
         double response = -Math.expm1(-seconds / bounded(smoothness, 0.01F, 0.5F, 0.08F));
         this.filteredMotion = this.filteredMotion.lerp(movement, response);
      }
      return this.filteredMotion;
   }

   private double sampleOffset(double halfRange) {
      return halfRange <= 0.0 ? 0.0 : this.random.nextDouble(-halfRange, halfRange);
   }

   public void reset() {
      this.target = null;
      this.pointTarget = null;
      this.randomAimTarget = null;
      this.motionTarget = null;
      this.readyNanos = this.lastPointNanos = 0L;
      this.nextPointVariationNanos = 0L;
      this.nextRandomAimNanos = this.lastMotionNanos = 0L;
      this.reactionEnabled = false;
      this.pointOffset = null;
      this.randomPointOffset = null;
      this.randomAimFractions = null;
      this.filteredMotion = null;
   }

   private static float bounded(float value, float minimum, float maximum, float fallback) {
      return Float.isFinite(value) ? Math.clamp(value, minimum, maximum) : fallback;
   }
}
