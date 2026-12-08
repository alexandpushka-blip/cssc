package tech.templar.util.system;
import tech.templar.util.misc.Selection;
import tech.templar.util.world.Best;
import tech.templar.ui.Windows;

import com.sun.jna.Platform;

public final class CpuSelectionState {
   public final Selection selection;
   public final CpuSelection controller;

   public CpuSelectionState() {
      Backend backend = null;

      Selection detected;
      try {
         if (Platform.isWindows()) {
            Windows windows = new Windows();
            backend = windows;
            detected = windows.selection();
         } else {
            detected = new Selection(0L, "CPU affinity is currently supported on Windows");
         }
      } catch (RuntimeException | LinkageError failure) {
         detected = new Selection(0L, "CPU topology unavailable: " + failure);
      }

      this.selection = detected;
      this.controller = new CpuSelection(backend, detected.mask(), CpuAffinityManager.LOG::warn, System::nanoTime);
      CpuAffinityManager.LOG.info("Best CPU cores: mask=0x{}, {}", Long.toUnsignedString(detected.mask(), 16), detected.reason());
   }
}
