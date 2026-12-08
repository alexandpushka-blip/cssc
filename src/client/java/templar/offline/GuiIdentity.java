package templar.offline;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class GuiIdentity {
   private static final String NUMBER = String.format(Locale.ROOT, "#%08d", ThreadLocalRandom.current().nextInt(100000000));

   private GuiIdentity() {
   }

   public static String number() {
      return NUMBER;
   }
}
