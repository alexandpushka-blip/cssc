package tech.templar.base.event;

import java.util.Arrays;

public class EventBus {
   public static volatile Listener[] listeners = new Listener[0];

   public static synchronized void register(Listener listener) {
      for (Listener currentListener : listeners) {
         if (currentListener == listener) {
            return;
         }
      }

      Listener[] updatedListeners = Arrays.copyOf(listeners, listeners.length + 1);
      updatedListeners[listeners.length] = listener;
      listeners = updatedListeners;
   }

   public static synchronized void unregister(Listener listener) {
      int listenerIndex = -1;

      for (int i = 0; i < listeners.length; i++) {
         if (listeners[i] == listener) {
            listenerIndex = i;
            break;
         }
      }

      if (listenerIndex != -1) {
         Listener[] updatedListeners = new Listener[listeners.length - 1];
         System.arraycopy(listeners, 0, updatedListeners, 0, listenerIndex);
         System.arraycopy(listeners, listenerIndex + 1, updatedListeners, listenerIndex, listeners.length - listenerIndex - 1);
         listeners = updatedListeners;
      }
   }

   public static <T extends Event> T post(T event) {
      for (Listener listener : listeners) {
         listener.onEvent(event);
      }

      return event;
   }
}
