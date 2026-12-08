package tech.templar.util.system;

import com.sun.jna.Callback;

public interface Errored extends Callback {
   void apply(int value, String text);
}
