package tech.templar.util.system;

import com.sun.jna.Callback;

public interface Disconnected extends Callback {
   void apply(int value, String text);
}
