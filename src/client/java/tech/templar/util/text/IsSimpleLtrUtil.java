package tech.templar.util.text;

public final class IsSimpleLtrUtil {
   public static boolean isSimpleLtr(String text) {
      int i = 0;

      while (i < text.length()) {
         int cp = text.codePointAt(i);
         i += Character.charCount(cp);
         if (cp < 32 || cp > 126) {
            switch (Character.getDirectionality(cp)) {
               case 0:
               case 3:
               case 4:
               case 5:
               case 7:
               case 8:
               case 12:
               case 13:
                  break;
               case 1:
               case 2:
               case 6:
               case 9:
               case 10:
               case 11:
               default:
                  return false;
            }
         }
      }

      return true;
   }
}
