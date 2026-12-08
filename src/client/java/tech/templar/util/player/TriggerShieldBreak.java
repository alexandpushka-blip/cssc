package tech.templar.util.player;

import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

/** A hotbar-only axe attack; selection and restoration use the normal carried-item sync. */
public final class TriggerShieldBreak {
   private static final int HOTBAR_SIZE = 9;

   private TriggerShieldBreak() { }

   public static int findAxeSlot(int selectedSlot, IntPredicate isAxe) {
      if (validSlot(selectedSlot) && isAxe.test(selectedSlot)) return selectedSlot;
      for (int slot = 0; slot < HOTBAR_SIZE; slot++) {
         if (isAxe.test(slot)) return slot;
      }
      return -1;
   }

   public static boolean attack(int previousSlot, int axeSlot, IntConsumer selectSlot, BooleanSupplier attack) {
      if (!validSlot(previousSlot) || !validSlot(axeSlot)) return false;
      if (previousSlot == axeSlot) return attack.getAsBoolean();
      try {
         selectSlot.accept(axeSlot);
         return attack.getAsBoolean();
      } finally {
         selectSlot.accept(previousSlot);
      }
   }

   private static boolean validSlot(int slot) {
      return slot >= 0 && slot < HOTBAR_SIZE;
   }
}
