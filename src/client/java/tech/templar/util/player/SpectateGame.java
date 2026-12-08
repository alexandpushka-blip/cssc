package tech.templar.util.player;

import com.sun.jna.Callback;

public interface SpectateGame extends Callback {
   void apply(String text);
}
