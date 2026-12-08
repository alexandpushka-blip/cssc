package tech.templar.ui;
import tech.templar.util.cache.Cache;
import tech.templar.util.misc.Selection;
import tech.templar.util.system.Backend;
import tech.templar.util.system.CpuCoreChooser;
import tech.templar.util.system.ProcessorGroupNative;
import tech.templar.util.ui.Core;

import com.sun.jna.Native;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.Kernel32Util;
import com.sun.jna.platform.win32.BaseTSD.ULONG_PTR;
import com.sun.jna.platform.win32.BaseTSD.ULONG_PTRByReference;
import com.sun.jna.platform.win32.WinNT.CACHE_RELATIONSHIP;
import com.sun.jna.platform.win32.WinNT.GROUP_AFFINITY;
import com.sun.jna.platform.win32.WinNT.PROCESSOR_RELATIONSHIP;
import com.sun.jna.platform.win32.WinNT.SYSTEM_LOGICAL_PROCESSOR_INFORMATION_EX;
import com.sun.jna.win32.W32APIOptions;
import java.util.ArrayList;
import java.util.List;

public final class Windows implements Backend {
   public final ProcessorGroupNative api = (ProcessorGroupNative)Native.load(
      "kernel32", ProcessorGroupNative.class, W32APIOptions.DEFAULT_OPTIONS
   );
   public final Kernel32 kernel = Kernel32.INSTANCE;
   public final Selection selection;

   public Windows() {
      if (Native.POINTER_SIZE == 8 && Short.toUnsignedInt(this.api.GetActiveProcessorGroupCount()) == 1) {
         long allowed = this.allowedMask();
         List<Cache> caches = new ArrayList<>();
         List<Core> cores = new ArrayList<>();

         for (SYSTEM_LOGICAL_PROCESSOR_INFORMATION_EX info : Kernel32Util.getLogicalProcessorInformationEx(2)) {
            if (info instanceof CACHE_RELATIONSHIP cache && Byte.toUnsignedInt(cache.level) == 3) {
               if (cache.groupMask.group != 0) {
                  throw new IllegalStateException("Unexpected cache CPU group");
               }

               caches.add(new Cache(cache.groupMask.mask.longValue(), Integer.toUnsignedLong(cache.cacheSize)));
            }
         }

         SYSTEM_LOGICAL_PROCESSOR_INFORMATION_EX[] sYSTEM_LOGICAL_PROCESSOR_INFORMATION_EX = Kernel32Util.getLogicalProcessorInformationEx(0);
         int value = sYSTEM_LOGICAL_PROCESSOR_INFORMATION_EX.length;

         for (int localValue = 0; localValue < value; localValue++) {
            if (sYSTEM_LOGICAL_PROCESSOR_INFORMATION_EX[localValue] instanceof PROCESSOR_RELATIONSHIP core) {
               if (Short.toUnsignedInt(core.groupCount) != 1 || core.groupMask.length != 1 || core.groupMask[0].group != 0) {
                  throw new IllegalStateException("Unexpected core CPU group");
               }

               cores.add(new Core(core.groupMask[0].mask.longValue(), Byte.toUnsignedInt(core.efficiencyClass)));
            }
         }

         this.selection = CpuCoreChooser.choose(allowed, caches, cores);
      } else {
         throw new IllegalStateException("Automatic CPU selection requires one 64-bit processor group");
      }
   }

   public Selection selection() {
      return this.selection;
   }

   @Override
   public long currentMask() {
      GROUP_AFFINITY affinity = new GROUP_AFFINITY();
      if (!this.api.GetThreadGroupAffinity(this.kernel.GetCurrentThread(), affinity)) {
         throw error("GetThreadGroupAffinity");
      } else if (affinity.group != 0) {
         throw new IllegalStateException("Thread belongs to another CPU group");
      } else {
         return affinity.mask.longValue();
      }
   }

   @Override
   public long allowedMask() {
      ULONG_PTRByReference process = new ULONG_PTRByReference();
      ULONG_PTRByReference system = new ULONG_PTRByReference();
      if (!this.kernel.GetProcessAffinityMask(this.kernel.GetCurrentProcess(), process, system)) {
         throw error("GetProcessAffinityMask");
      } else {
         long mask = process.getValue().longValue();
         if (mask == 0L) {
            throw new IllegalStateException("Empty process CPU mask");
         } else {
            return mask;
         }
      }
   }

   @Override
   public void setMask(long mask) {
      if (mask == 0L) {
         throw new IllegalArgumentException("Empty thread CPU mask");
      } else {
         ULONG_PTR previous = this.api.SetThreadAffinityMask(this.kernel.GetCurrentThread(), new ULONG_PTR(mask));
         if (previous == null || previous.longValue() == 0L) {
            throw error("SetThreadAffinityMask");
         }
      }
   }

   public static IllegalStateException error(String api) {
      return new IllegalStateException(api + " failed, Windows error " + Native.getLastError());
   }
}
