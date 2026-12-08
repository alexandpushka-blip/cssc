package tech.templar.world;
import tech.templar.util.math.PyramidPlan;
import tech.templar.util.math.Region;

import java.util.ArrayList;
import java.util.List;

public final class DimensionUtil {
   public static final float OFFSET = 3.2F;
   public static final int LEVELS = 3;

   public static int dimension(int size, int level) {
      int divisor = 1 << level + 1;
      return Math.max(1, (size + divisor - 1) / divisor);
   }

   public static List<PyramidPlan> create(int width, int height, List<Region> requests) {
      if (width > 0 && height > 0 && !requests.isEmpty()) {
         List<PyramidPlan> passes = new ArrayList<>();

         for (int i = 0; i < 3; i++) {
            passes.add(new PyramidPlan(i - 1, i, true, dimension(width, i), dimension(height, i), List.of()));
         }

         for (int i = 1; i >= 0; i--) {
            passes.add(new PyramidPlan(i + 1, i, false, dimension(width, i), dimension(height, i), List.of()));
         }

         double padX = 8.0;
         double padY = 8.0;

         for (int i = passes.size() - 1; i >= 0; i--) {
            PyramidPlan pass = passes.get(i);
            List<Region> regions = new ArrayList<>();

            for (Region request : requests) {
               Region bounds = new Region(
                  clamp((int)Math.floor((request.x0() - padX) * pass.width() / width), pass.width()),
                  clamp((int)Math.floor((request.y0() - padY) * pass.height() / height), pass.height()),
                  clamp((int)Math.ceil((request.x1() + padX) * pass.width() / width), pass.width()),
                  clamp((int)Math.ceil((request.y1() + padY) * pass.height() / height), pass.height())
               );
               if (bounds.x0() < bounds.x1() && bounds.y0() < bounds.y1()) {
                  merge(regions, bounds);
               }
            }

            passes.set(i, new PyramidPlan(pass.sourceLevel(), pass.targetLevel(), pass.down(), pass.width(), pass.height(), List.copyOf(regions)));
            int sourceWidth = pass.sourceLevel() < 0 ? width : dimension(width, pass.sourceLevel());
            int sourceHeight = pass.sourceLevel() < 0 ? height : dimension(height, pass.sourceLevel());
            padX += 4.2F * width / sourceWidth + (double)width / pass.width();
            padY += 4.2F * height / sourceHeight + (double)height / pass.height();
         }

         return List.copyOf(passes);
      } else {
         return List.of();
      }
   }

   public static int clamp(int value, int max) {
      return Math.clamp(value, 0, max);
   }

   public static long area(Region bounds) {
      return (long)(bounds.x1() - bounds.x0()) * (bounds.y1() - bounds.y0());
   }

   public static void merge(List<Region> regions, Region next) {
      boolean changed;
      do {
         changed = false;

         for (int i = regions.size() - 1; i >= 0; i--) {
            Region current = regions.get(i);
            Region union = next.union(current);
            if (next.overlaps(current) && area(union) <= area(next) + area(current)) {
               regions.remove(i);
               next = union;
               changed = true;
            }
         }
      } while (changed);

      regions.add(next);
   }
}
