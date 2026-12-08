package tech.templar.util.system;
import tech.templar.base.event.Move;
import tech.templar.render.BlurAware;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import lombok.Generated;

public final class TaskScheduler implements BlurAware {
   public static final ConcurrentLinkedQueue<Task> tasks = new ConcurrentLinkedQueue<>();
   public static final ConcurrentLinkedQueue<TasksPreMotion> tasksPreMotion = new ConcurrentLinkedQueue<>();
   public static final ConcurrentLinkedQueue<TasksPostMotion> tasksPostMotion = new ConcurrentLinkedQueue<>();
   public static final ConcurrentLinkedQueue<TimeTask> timeTasks = new ConcurrentLinkedQueue<>();
   public static final ConcurrentLinkedQueue<TimeTask> timeTasksPostMotion = new ConcurrentLinkedQueue<>();
   public static final List<Task> tasksSnapshot = new ArrayList<>();
   public static final List<TasksPreMotion> preMotionSnapshot = new ArrayList<>();
   public static final List<TasksPostMotion> postMotionSnapshot = new ArrayList<>();
   public static final List<TimeTask> timeTasksSnapshot = new ArrayList<>();
   public static final List<TimeTask> timeTasksPostMotionSnapshot = new ArrayList<>();
   public static boolean tasksSnapshotInUse;
   public static boolean preMotionSnapshotInUse;
   public static boolean postMotionSnapshotInUse;
   public static boolean timeTasksSnapshotInUse;
   public static boolean timeTasksPostMotionSnapshotInUse;
   public static Task lastTask = null;
   public static TasksPreMotion lastTaskPreMotion = null;
   public static TasksPostMotion lastTaskPostMotion = null;

   public static void addTask(Task task) {
      for (Task existing : tasks) {
         if (existing.runnable != null && task.runnable != null && existing.runnable.equals(task.runnable)) {
            return;
         }
      }

      lastTask = task;
      tasks.add(task);
   }

   public static void addTaskPostMotion(TasksPostMotion task) {
      for (TasksPostMotion existing : tasksPostMotion) {
         if (existing.runnable != null && task.runnable != null && existing.runnable.equals(task.runnable)) {
            return;
         }
      }

      lastTaskPostMotion = task;
      tasksPostMotion.add(task);
   }

   public static void addTaskPreMotion(TasksPreMotion task) {
      for (TasksPreMotion existing : tasksPreMotion) {
         if (existing.runnable != null && task.runnable != null && existing.runnable.equals(task.runnable)) {
            return;
         }
      }

      lastTaskPreMotion = task;
      tasksPreMotion.add(task);
   }

   public static void addTimeTask(TimeTask task) {
      timeTasks.add(task);
   }

   public static void addTimeTaskPostMotion(TimeTask task) {
      timeTasksPostMotion.add(task);
   }

   public static void updateTasks(Move e) {
      if ((lastTask != null || lastTaskPreMotion != null || lastTaskPostMotion != null)
         && (
            lastTask != null && lastTask.ticksExisted < lastTask.duration.getAsInt()
               || lastTaskPreMotion != null && lastTaskPreMotion.ticksExisted < lastTaskPreMotion.duration.getAsInt()
               || lastTaskPostMotion != null && lastTaskPostMotion.ticksExisted < lastTaskPostMotion.duration.getAsInt()
         )) {
         e.setForward(0.0F);
         e.setStrafe(0.0F);
         e.setJump(false);
         e.setSneak(false);
         e.setSprint(false);
         e.cancel();
      }
   }

   public static void updateTasksTick() {
      if (!tasks.isEmpty()) {
         boolean borrowed = !tasksSnapshotInUse;
         List<Task> copy = borrowed ? tasksSnapshot : new ArrayList<>(tasks);
         if (borrowed) {
            tasksSnapshotInUse = true;
            copy.addAll(tasks);
         }

         try {
            for (Task task : copy) {
               task.ticksExisted++;
               if (task.condition.getAsBoolean() && task.ticksExisted - 1 >= task.ticksToRun.getAsInt() && task.runnable != null) {
                  task.runnable.run();
                  task.runnable = null;
               }
            }
         } finally {
            if (borrowed) {
               copy.clear();
               tasksSnapshotInUse = false;
            }
         }

         tasks.removeIf(taskx -> !taskx.condition.getAsBoolean() || taskx.ticksExisted - 1 >= taskx.duration.getAsInt());
      }
   }

   public static void updateTasksPreMotion() {
      if (!tasksPreMotion.isEmpty()) {
         boolean borrowed = !preMotionSnapshotInUse;
         List<TasksPreMotion> copy = borrowed ? preMotionSnapshot : new ArrayList<>(tasksPreMotion);
         if (borrowed) {
            preMotionSnapshotInUse = true;
            copy.addAll(tasksPreMotion);
         }

         try {
            for (TasksPreMotion task : copy) {
               task.ticksExisted++;
               if (task.condition.getAsBoolean() && task.ticksExisted - 1 >= task.ticksToRun.getAsInt() && task.runnable != null) {
                  task.runnable.run();
                  task.runnable = null;
               }
            }
         } finally {
            if (borrowed) {
               copy.clear();
               preMotionSnapshotInUse = false;
            }
         }

         tasksPreMotion.removeIf(taskx -> !taskx.condition.getAsBoolean() || taskx.ticksExisted - 1 >= taskx.duration.getAsInt());
      }
   }

   public static void updateTasksPostMotion() {
      if (!tasksPostMotion.isEmpty()) {
         boolean borrowed = !postMotionSnapshotInUse;
         List<TasksPostMotion> copy = borrowed ? postMotionSnapshot : new ArrayList<>(tasksPostMotion);
         if (borrowed) {
            postMotionSnapshotInUse = true;
            copy.addAll(tasksPostMotion);
         }

         try {
            for (TasksPostMotion task : copy) {
               task.ticksExisted++;
               if (task.condition.getAsBoolean() && task.ticksExisted - 1 >= task.ticksToRun.getAsInt() && task.runnable != null) {
                  task.runnable.run();
                  task.runnable = null;
               }
            }
         } finally {
            if (borrowed) {
               copy.clear();
               postMotionSnapshotInUse = false;
            }
         }

         tasksPostMotion.removeIf(taskx -> !taskx.condition.getAsBoolean() || taskx.ticksExisted - 1 >= taskx.duration.getAsInt());
      }
   }

   public static void updateTimeTasksTick() {
      if (!timeTasks.isEmpty()) {
         boolean borrowed = !timeTasksSnapshotInUse;
         List<TimeTask> copy = borrowed ? timeTasksSnapshot : new ArrayList<>(timeTasks);
         if (borrowed) {
            timeTasksSnapshotInUse = true;
            copy.addAll(timeTasks);
         }

         try {
            for (TimeTask task : copy) {
               task.ticksExisted++;
               if (task.condition.getAsBoolean() && task.ticksExisted - 1L >= task.duration.getAsInt() && task.runnable != null) {
                  task.runnable.run();
                  task.runnable = null;
               }
            }
         } finally {
            if (borrowed) {
               copy.clear();
               timeTasksSnapshotInUse = false;
            }
         }

         timeTasks.removeIf(taskx -> !taskx.condition.getAsBoolean() || taskx.ticksExisted - 1L >= taskx.duration.getAsInt());
      }
   }

   public static void updateTimeTasksPostMotion() {
      if (!timeTasksPostMotion.isEmpty()) {
         boolean borrowed = !timeTasksPostMotionSnapshotInUse;
         List<TimeTask> copy = borrowed ? timeTasksPostMotionSnapshot : new ArrayList<>(timeTasksPostMotion);
         if (borrowed) {
            timeTasksPostMotionSnapshotInUse = true;
            copy.addAll(timeTasksPostMotion);
         }

         try {
            for (TimeTask task : copy) {
               task.ticksExisted++;
               if (task.condition.getAsBoolean() && task.ticksExisted - 1L >= task.duration.getAsInt() && task.runnable != null) {
                  task.runnable.run();
                  task.runnable = null;
               }
            }
         } finally {
            if (borrowed) {
               copy.clear();
               timeTasksPostMotionSnapshotInUse = false;
            }
         }

         timeTasksPostMotion.removeIf(taskx -> !taskx.condition.getAsBoolean() || taskx.ticksExisted - 1L >= taskx.duration.getAsInt());
      }
   }

   public static boolean checkTasks() {
      return tasks.isEmpty();
   }

   public static boolean checkTasksPostMotion() {
      return tasksPostMotion.isEmpty();
   }

   public static boolean checkTasksPreMotion() {
      return tasksPreMotion.isEmpty();
   }

   public static boolean checkTimeTasks() {
      return timeTasks.isEmpty();
   }

   @Generated
   public TaskScheduler() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
