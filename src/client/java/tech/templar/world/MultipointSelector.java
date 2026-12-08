package tech.templar.world;

import java.util.List;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import tech.templar.base.setting.Multipoints;

/** Acquires the nearest aim point, then cycles through visible points in editor order. */
public final class MultipointSelector {
   private final LongSupplier clock;
   private Object target;
   private List<Vec3> points;
   private int selected = -1;
   private long selectedNanos;

   public MultipointSelector() {
      this(System::nanoTime);
   }

   MultipointSelector(LongSupplier clock) {
      this.clock = clock;
   }

   public Vec3 select(Object target, Multipoints setting, AABB bounds, Vec3 eye, Vec3 look,
      Predicate<Vec3> allowed, float intervalMillis) {
      List<Vec3> current = setting.getValue();
      if (this.target != target || this.points != current) {
         this.reset();
         this.target = target;
         this.points = current;
      }
      if (current.isEmpty()) return null;

      long now = this.clock.getAsLong();
      long interval = (long)((Float.isFinite(intervalMillis) ? Math.clamp(intervalMillis, 100.0F, 3000.0F) : 500.0F)
         * 1_000_000.0);
      if (this.selected < 0) {
         double best = -Double.MAX_VALUE;
         for (int i = 0; i < current.size(); i++) {
            Vec3 candidate = setting.worldPoint(current.get(i), bounds);
            double alignment = candidate.subtract(eye).normalize().dot(look);
            if (alignment > best && allowed.test(candidate)) {
               best = alignment;
               this.selected = i;
            }
         }
         this.selectedNanos = now;
      } else {
         Vec3 candidate = setting.worldPoint(current.get(this.selected), bounds);
         if (now - this.selectedNanos < interval && allowed.test(candidate)) return candidate;

         int previous = this.selected;
         this.selected = -1;
         for (int step = 1; step <= current.size(); step++) {
            int index = (int)(((long)previous + step) % current.size());
            if (allowed.test(setting.worldPoint(current.get(index), bounds))) {
               this.selected = index;
               break;
            }
         }
         this.selectedNanos = now;
      }
      return this.selected < 0 ? null : setting.worldPoint(current.get(this.selected), bounds);
   }

   public void reset() {
      this.target = null;
      this.points = null;
      this.selected = -1;
      this.selectedNanos = 0L;
   }
}
