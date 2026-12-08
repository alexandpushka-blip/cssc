package tech.templar.util.player;

import com.sun.jna.Callback;

public interface JoinRequest extends Callback {
   void apply(User user);
}
