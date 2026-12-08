package tech.templar.util.text;
import tech.templar.render.core.Color;
import tech.templar.render.Font;
import tech.templar.render.UiTextBatch;

public final class TextWidth {
   public static float width(Font font, String value) {
      Font actual = UiTextBatch.renderFont(font);
      float scale = UiTextBatch.textScale();
      float digitWidth = actual.getDigitWidth() / scale;
      float width = 0.0F;

      for (int i = 0; i < value.length(); i++) {
         char character = value.charAt(i);
         width += isDigit(character) ? digitWidth : (character != '\n' && character != 167 ? actual.getGlyph(character).width() / scale : 0.0F);
      }

      return width;
   }

   public static void draw(Font font, String value, float x, float y, Color color) {
      UiTextBatch.tabularText(font, value, x, y, color);
   }

   public static boolean isDigit(char character) {
      return character >= '0' && character <= '9';
   }
}
