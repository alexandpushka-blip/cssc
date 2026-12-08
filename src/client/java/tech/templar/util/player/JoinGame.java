package tech.templar.util.player;

import com.sun.jna.Callback;

public interface JoinGame extends Callback {
   void apply(String text);
}
