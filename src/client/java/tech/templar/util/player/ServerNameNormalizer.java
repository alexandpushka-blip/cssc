package tech.templar.util.player;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ServerNameNormalizer {
   public static final Pattern FORMATTING = Pattern.compile("§.");
   public static final Pattern NUMBER = Pattern.compile("(?:#|№|анарх(?:ия|ии|ию)?|лайт|страниц[аыу]?|сервер)\\s*[:#№-]*\\s*([0-9]{1,3})(?![0-9.])");

   public static String normalize(String value) {
      return value == null
         ? ""
         : FORMATTING.matcher(Normalizer.normalize(value, Form.NFKC)).replaceAll("").toLowerCase(Locale.ROOT).replace('ё', 'е').replace(' ', ' ').trim();
   }

   public static boolean isMenu(String title) {
      String text = normalize(title);
      return text.contains("лайт") && text.contains("анарх");
   }

   public static int number(int count, String name) {
      if (count <= 0) {
         return -1;
      } else if (count > 1) {
         return count;
      } else {
         String text = normalize(name);
         Matcher matcher = NUMBER.matcher(text);
         if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
         } else {
            return text.matches("[0-9]{1,3}") ? Integer.parseInt(text) : 1;
         }
      }
   }
}
