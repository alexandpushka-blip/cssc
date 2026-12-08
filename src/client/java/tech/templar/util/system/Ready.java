package tech.templar.util.system;
import tech.templar.util.player.User;

import com.sun.jna.Callback;

public interface Ready extends Callback {
   void apply(User user);
}
