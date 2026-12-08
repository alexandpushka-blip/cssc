package tech.templar.util.system;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

public class TasksPostMotion {
   public IntSupplier duration;
   public int ticksExisted;
   public IntSupplier ticksToRun;
   public Runnable runnable;
   public BooleanSupplier condition;

   public TasksPostMotion(IntSupplier duration, Runnable runnable) {
      this.duration = duration;
      this.ticksToRun = duration;
      this.runnable = runnable;
      this.condition = () -> true;
   }

   public TasksPostMotion(IntSupplier duration, IntSupplier ticksToRun, Runnable runnable) {
      this.duration = duration;
      this.ticksToRun = ticksToRun;
      this.runnable = runnable;
      this.condition = () -> true;
   }

   public TasksPostMotion(IntSupplier duration, Runnable runnable, BooleanSupplier condition) {
      this.duration = duration;
      this.ticksToRun = duration;
      this.runnable = runnable;
      this.condition = condition;
   }

   public TasksPostMotion(IntSupplier duration, IntSupplier ticksToRun, Runnable runnable, BooleanSupplier condition) {
      this.duration = duration;
      this.ticksToRun = ticksToRun;
      this.runnable = runnable;
      this.condition = condition;
   }
}
