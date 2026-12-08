package tech.templar.util.text;

public final class FormattingDetector {
   public static boolean unchanged(String text) {
      return text == null || text.indexOf(167) < 0;
   }
}
