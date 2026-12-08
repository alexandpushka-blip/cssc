package tech.templar.render.ambience;

import java.util.ArrayList;
import java.util.List;
import tech.templar.render.ambience.SnowGeometry.Point;
import tech.templar.render.ambience.SnowGeometry.Rect;

/** Disjoint snow regions: repeated contacts compact only the overlapping part of a footprint. */
public final class SnowCover {
   public static final int ACCUMULATION_TICKS = 80;
   public static final int MAX_COMPACTION = 4;
   private static final long RECOVERY_TICKS = 20L * 60L;
   private final Rect rectangle;
   private final long exposedAt;
   private List<Region> regions;
   private long nextRecovery = Long.MAX_VALUE;

   public SnowCover(Rect rectangle, long exposedAt) {
      this.rectangle = rectangle;
      this.exposedAt = exposedAt;
      this.regions = List.of(new Region(rectangle.polygon(), 0, Long.MAX_VALUE));
   }

   public record Region(List<Point> polygon, int compaction, long recoversAt) {
   }

   public List<Region> regions() {
      return regions;
   }

   public double accumulation(long tick) {
      return Math.clamp((tick - exposedAt) / (double)ACCUMULATION_TICKS, 0.0, 1.0);
   }

   public boolean needsUpdates(long tick) {
      return tick - exposedAt < ACCUMULATION_TICKS || nextRecovery != Long.MAX_VALUE;
   }

   public SnowCover clipped(Rect bounds) {
      Rect overlap = SnowGeometry.intersection(rectangle, bounds);
      if (!bounds.equals(overlap)) {
         throw new IllegalArgumentException("A retained snow patch must lie inside its previous surface");
      }
      SnowCover clipped = new SnowCover(bounds, exposedAt);
      List<Region> parts = new ArrayList<>();
      for (Region region : regions) {
         List<Point> polygon = SnowGeometry.intersect(region.polygon, bounds.polygon());
         if (!polygon.isEmpty()) {
            parts.add(new Region(polygon, region.compaction, region.recoversAt));
         }
      }
      clipped.regions = parts;
      clipped.nextRecovery = parts.stream().mapToLong(Region::recoversAt).min().orElse(Long.MAX_VALUE);
      return clipped;
   }

   public boolean stamp(List<Point> footprint, long tick) {
      List<Point> clipped = SnowGeometry.intersect(footprint, rectangle.polygon());
      if (clipped.isEmpty() || accumulation(tick) < 0.15) {
         return false;
      }
      recover(tick);
      List<Region> next = new ArrayList<>();
      for (Region region : regions) {
         List<Point> overlap = SnowGeometry.intersect(region.polygon, clipped);
         if (overlap.isEmpty()) {
            next.add(region);
            continue;
         }
         if (region.compaction == MAX_COMPACTION) {
            // Bare ground cannot get deeper; avoid fragmenting it on every turn in place.
            next.add(new Region(region.polygon, MAX_COMPACTION, tick + RECOVERY_TICKS));
            continue;
         }
         for (List<Point> outside : SnowGeometry.subtract(region.polygon, clipped)) {
            next.add(new Region(outside, region.compaction, region.recoversAt));
         }
         next.add(new Region(overlap, Math.min(MAX_COMPACTION, region.compaction + 1), tick + RECOVERY_TICKS));
      }
      regions = next;
      nextRecovery = regions.stream().mapToLong(Region::recoversAt).min().orElse(Long.MAX_VALUE);
      return true;
   }

   public boolean recover(long tick) {
      if (tick < nextRecovery) {
         return false;
      }
      List<Region> next = new ArrayList<>(regions.size());
      nextRecovery = Long.MAX_VALUE;
      boolean compacted = false;
      for (Region region : regions) {
         int depth = region.compaction;
         long at = region.recoversAt;
         if (at <= tick) {
            int restored = (int)Math.min(depth, 1L + (tick - at) / 20L);
            depth -= restored;
            at = depth == 0 ? Long.MAX_VALUE : at + restored * 20L;
         }
         compacted |= depth > 0;
         nextRecovery = Math.min(nextRecovery, at);
         next.add(new Region(region.polygon, depth, at));
      }
      regions = compacted ? next : List.of(new Region(rectangle.polygon(), 0, Long.MAX_VALUE));
      return true;
   }
}
