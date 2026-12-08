package tech.templar.util.player;

import com.sun.jna.Structure;
import java.util.List;

public final class User extends Structure {
   public String userId;
   public String username;
   public String discriminator;
   public String avatar;

   public User() {
      this.setStringEncoding("UTF-8");
   }

   public List<String> getFieldOrder() {
      return List.of("userId", "username", "discriminator", "avatar");
   }
}
