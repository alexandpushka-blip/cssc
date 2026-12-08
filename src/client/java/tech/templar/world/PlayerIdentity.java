package tech.templar.world;
import tech.templar.util.world.Identity;

public final class PlayerIdentity {
   public static final String FALLBACK_LOGIN = System.getProperty("templar.profile.name", "Player");
   public static volatile Identity cached = new Identity(FALLBACK_LOGIN, Integer.getInteger("templar.profile.uid", 1));

   public static Identity current() {
      return cached;
   }
}
