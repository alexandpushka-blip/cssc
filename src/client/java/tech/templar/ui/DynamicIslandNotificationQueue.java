package tech.templar.ui;

import java.util.ArrayDeque;

public final class DynamicIslandNotificationQueue {
   public static final long DISPLAY_MS = 1100L;
   public static final int MAX_QUEUED = 32;
   private static final ArrayDeque<Entry> QUEUE = new ArrayDeque<>();

   private DynamicIslandNotificationQueue() {
   }

   public static synchronized void add(Notification notification) {
      if (QUEUE.size() >= MAX_QUEUED) {
         QUEUE.removeLast();
      }
      QUEUE.addLast(new Entry(notification));
   }

   public static synchronized Notification current() {
      long now = System.currentTimeMillis();
      while (!QUEUE.isEmpty()) {
         Entry entry = QUEUE.peekFirst();
         if (entry.startedAt == 0L) {
            entry.startedAt = now;
         }
         if (now - entry.startedAt < DISPLAY_MS) {
            return entry.notification;
         }
         QUEUE.removeFirst();
      }
      return null;
   }

   private static final class Entry {
      private final Notification notification;
      private long startedAt;

      private Entry(Notification notification) {
         this.notification = notification;
      }
   }
}
