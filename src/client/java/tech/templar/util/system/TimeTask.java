package tech.templar.util.system;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

public class TimeTask {
   public IntSupplier duration;
   public Runnable runnable;
   public BooleanSupplier condition;
   public long ticksExisted;

   public TimeTask(IntSupplier ticks, Runnable runnable, BooleanSupplier condition) {
      this.duration = ticks;
      this.runnable = runnable;
      this.condition = condition;
   }
}
