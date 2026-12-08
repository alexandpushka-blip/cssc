package tech.templar.util.system;
import tech.templar.util.cache.Cache;
import tech.templar.util.misc.Selection;
import tech.templar.util.ui.Core;

import java.util.List;

public final class CpuCoreChooser {
   public static Selection choose(long allowed, List<Cache> caches, List<Core> cores) {
      if (allowed == 0L) {
         return new Selection(0L, "no allowed CPUs");
      }

      long[] sizes = new long[64];
      int[] classes = new int[64];
      long cacheCoverage = 0L;
      long coreCoverage = 0L;

      for (Cache cache : caches) {
         if (cache.bytes() > 0L) {
            long mask = cache.mask() & allowed;
            cacheCoverage |= mask;

            for (int cpu = 0; cpu < 64; cpu++) {
               if ((mask & 1L << cpu) != 0L) {
                  sizes[cpu] = Math.max(sizes[cpu], cache.bytes());
               }
            }
         }
      }

      if (cacheCoverage == allowed) {
         long min = Long.MAX_VALUE;
         long max = 0L;
         long preferred = 0L;

         for (int cpu = 0; cpu < 64; cpu++) {
            if ((allowed & 1L << cpu) != 0L) {
               min = Math.min(min, sizes[cpu]);
               max = Math.max(max, sizes[cpu]);
            }
         }

         if (max > min) {
            for (int cpu = 0; cpu < 64; cpu++) {
               if ((allowed & 1L << cpu) != 0L && sizes[cpu] == max) {
                  preferred |= 1L << cpu;
               }
            }

            return new Selection(preferred, "larger L3 cache (" + max / 1048576L + " MiB)");
         }
      }

      for (Core core : cores) {
         if (core.performanceClass() >= 0 && core.performanceClass() <= 255) {
            long mask = core.mask() & allowed;
            coreCoverage |= mask;

            for (int cpu = 0; cpu < 64; cpu++) {
               if ((mask & 1L << cpu) != 0L) {
                  classes[cpu] = Math.max(classes[cpu], core.performanceClass());
               }
            }
         }
      }

      if (coreCoverage == allowed) {
         int min = 256;
         int max = -1;
         long preferred = 0L;

         for (int cpu = 0; cpu < 64; cpu++) {
            if ((allowed & 1L << cpu) != 0L) {
               min = Math.min(min, classes[cpu]);
               max = Math.max(max, classes[cpu]);
            }
         }

         if (max > min) {
            for (int cpu = 0; cpu < 64; cpu++) {
               if ((allowed & 1L << cpu) != 0L && classes[cpu] == max) {
                  preferred |= 1L << cpu;
               }
            }

            return new Selection(preferred, "performance cores (class " + max + ")");
         }
      }

      return new Selection(0L, coreCoverage == allowed ? "allowed cores have equal topology" : "incomplete CPU topology");
   }
}
