package tech.templar.util.system;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

public class TasksPreMotion {
   public IntSupplier duration;
   public IntSupplier ticksToRun;
   public Runnable runnable;
   public BooleanSupplier condition;
   public int ticksExisted;

   public TasksPreMotion(IntSupplier duration, IntSupplier ticksToRun, Runnable runnable, BooleanSupplier condition) {
      this.duration = duration;
      this.ticksToRun = ticksToRun;
      this.runnable = runnable;
      this.condition = condition;
   }
}
