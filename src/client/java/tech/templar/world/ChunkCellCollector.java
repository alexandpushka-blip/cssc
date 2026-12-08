package tech.templar.world;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.function.LongPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ChunkCellCollector {
   public static LongSet collect(AABB bounds) {
      LongSet cells = new LongOpenHashSet();
      if (bounds != null && finite(new Vec3(bounds.minX, bounds.minY, bounds.minZ)) && finite(new Vec3(bounds.maxX, bounds.maxY, bounds.maxZ))) {
         int minX = (int)Math.floor(bounds.minX);
         int minY = (int)Math.floor(bounds.minY);
         int minZ = (int)Math.floor(bounds.minZ);
         int maxX = (int)Math.ceil(bounds.maxX) - 1;
         int maxY = (int)Math.ceil(bounds.maxY) - 1;
         int maxZ = (int)Math.ceil(bounds.maxZ) - 1;
         long width = (long)maxX - minX + 1L;
         long height = (long)maxY - minY + 1L;
         long depth = (long)maxZ - minZ + 1L;
         if (width > 0L && height > 0L && depth > 0L && width <= 32L && height <= 32L && depth <= 32L) {
            for (int x = minX; x <= maxX; x++) {
               for (int y = minY; y <= maxY; y++) {
                  for (int z = minZ; z <= maxZ; z++) {
                     cells.add(BlockPos.asLong(x, y, z));
                  }
               }
            }

            return cells;
         } else {
            return cells;
         }
      } else {
         return cells;
      }
   }

   public static LongSet collectView(AABB bounds, Vec3 camera) {
      LongSet target = collect(bounds);
      if (!target.isEmpty() && finite(camera)) {
         LongSet cells = collect(bounds.minmax(new AABB(camera, camera)));
         if (cells.isEmpty()) {
            return target;
         }

         double[] eye = new double[]{camera.x, camera.y, camera.z};
         double[] low = new double[]{bounds.minX - camera.x, bounds.minY - camera.y, bounds.minZ - camera.z};
         double[] high = new double[]{bounds.maxX - camera.x, bounds.maxY - camera.y, bounds.maxZ - camera.z};
         LongIterator iterator = cells.iterator();

         while (iterator.hasNext()) {
            long key = iterator.nextLong();
            if (!intersectsView(key, eye, low, high)) {
               iterator.remove();
            }
         }

         return cells;
      } else {
         return target;
      }
   }

   public static boolean intersectsView(long key, double[] eye, double[] low, double[] high) {
      double enter = 0.0;
      double exit = 1.0;

      for (int axis = 0; axis < 3; axis++) {
         int cell = axis == 0 ? BlockPos.getX(key) : (axis == 1 ? BlockPos.getY(key) : BlockPos.getZ(key));
         double upper = cell + 1.0 - eye[axis];
         double lower = cell - eye[axis];
         if (low[axis] == 0.0) {
            if (upper <= 0.0) {
               return false;
            }
         } else if (low[axis] > 0.0) {
            exit = Math.min(exit, upper / low[axis]);
         } else {
            enter = Math.max(enter, upper / low[axis]);
         }

         if (high[axis] == 0.0) {
            if (lower >= 0.0) {
               return false;
            }
         } else if (high[axis] > 0.0) {
            enter = Math.max(enter, lower / high[axis]);
         } else {
            exit = Math.min(exit, lower / high[axis]);
         }

         if (enter >= exit) {
            return false;
         }
      }

      return true;
   }

   public static LongSet collect(Vec3 from, Vec3 to, LongPredicate occupied) {
      LongSet crossed = new LongOpenHashSet();
      LongSet result = new LongOpenHashSet();
      if (finite(from) && finite(to) && !(from.distanceToSqr(to) > 16384.0)) {
         for (int i = 0; i < 8; i++) {
            double ox = (i & 1) == 0 ? -0.1 : 0.1;
            double oy = (i & 2) == 0 ? -0.1 : 0.1;
            double oz = (i & 4) == 0 ? -0.1 : 0.1;
            trace(from.add(ox, oy, oz), to.add(ox, oy, oz), crossed);
         }

         LongIterator longIterator = crossed.iterator();

         while (longIterator.hasNext()) {
            long key = (Long)longIterator.next();
            if (occupied.test(key)) {
               int x = BlockPos.getX(key);
               int y = BlockPos.getY(key);
               int z = BlockPos.getZ(key);

               for (int dx = -1; dx <= 1; dx++) {
                  for (int dy = -1; dy <= 1; dy++) {
                     for (int dz = -1; dz <= 1; dz++) {
                        result.add(BlockPos.asLong(x + dx, y + dy, z + dz));
                     }
                  }
               }
            }
         }

         return result;
      } else {
         return result;
      }
   }

   public static boolean finite(Vec3 point) {
      return point != null && Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
   }

   public static void trace(Vec3 from, Vec3 to, LongSet cells) {
      int x = (int)Math.floor(from.x);
      int y = (int)Math.floor(from.y);
      int z = (int)Math.floor(from.z);
      int ex = (int)Math.floor(to.x);
      int ey = (int)Math.floor(to.y);
      int ez = (int)Math.floor(to.z);
      double dx = to.x - from.x;
      double dy = to.y - from.y;
      double dz = to.z - from.z;
      int sx = Double.compare(dx, 0.0);
      int sy = Double.compare(dy, 0.0);
      int sz = Double.compare(dz, 0.0);
      double tx = boundary(from.x, x, dx, sx);
      double ty = boundary(from.y, y, dy, sy);
      double tz = boundary(from.z, z, dz, sz);
      double ix = dx == 0.0 ? Double.POSITIVE_INFINITY : 1.0 / Math.abs(dx);
      double iy = dy == 0.0 ? Double.POSITIVE_INFINITY : 1.0 / Math.abs(dy);
      double iz = dz == 0.0 ? Double.POSITIVE_INFINITY : 1.0 / Math.abs(dz);

      for (int step = 0; step < 512; step++) {
         cells.add(BlockPos.asLong(x, y, z));
         if (x == ex && y == ey && z == ez) {
            break;
         }

         double next = Math.min(tx, Math.min(ty, tz));
         if (tx <= next) {
            x += sx;
            tx += ix;
         }

         if (ty <= next) {
            y += sy;
            ty += iy;
         }

         if (tz <= next) {
            z += sz;
            tz += iz;
         }
      }
   }

   public static double boundary(double start, int cell, double delta, int step) {
      return delta == 0.0 ? Double.POSITIVE_INFINITY : ((step > 0 ? cell + 1 : cell) - start) / delta;
   }

   public static LongSet changedSections(LongSet previous, LongSet current) {
      LongSet sections = new LongOpenHashSet();
      LongIterator longIterator = previous.iterator();

      while (longIterator.hasNext()) {
         long key = (Long)longIterator.next();
         if (!current.contains(key)) {
            addSections(key, sections);
         }
      }

      longIterator = current.iterator();

      while (longIterator.hasNext()) {
         long key = (Long)longIterator.next();
         if (!previous.contains(key)) {
            addSections(key, sections);
         }
      }

      return sections;
   }

   public static void addSections(long key, LongSet sections) {
      int x = BlockPos.getX(key);
      int y = BlockPos.getY(key);
      int z = BlockPos.getZ(key);

      for (int sx = x - 1 >> 4; sx <= x + 1 >> 4; sx++) {
         for (int sy = y - 1 >> 4; sy <= y + 1 >> 4; sy++) {
            for (int sz = z - 1 >> 4; sz <= z + 1 >> 4; sz++) {
               sections.add(SectionPos.asLong(sx, sy, sz));
            }
         }
      }
   }
}
