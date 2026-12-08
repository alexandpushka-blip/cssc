package tech.templar.util.system;
import tech.templar.util.misc.Selection;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CpuAffinityManager {
   public static final Logger LOG = LoggerFactory.getLogger("TemplarCpuCores");

   public static void initialize() {
      CpuAffinityState.STATE.selection.available();
   }

   public static Selection selection() {
      return CpuAffinityState.STATE.selection;
   }

   public static void update(boolean enabled) {
      CpuAffinityState.STATE.controller.update(enabled);
   }

   public static void restore() {
      update(false);
   }
}
