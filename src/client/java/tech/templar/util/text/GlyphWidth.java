package tech.templar.util.text;
import tech.templar.util.math.Easing;
import tech.templar.util.render.Animation;
import tech.templar.render.Font;

public final class GlyphWidth {
   public final String character;
   public boolean removing;
   public final Animation animation = new Animation(180L, Easing.EASE_OUT_QUART);
   public Font widthFont;
   public float width;

   public GlyphWidth(String character) {
      this.character = character;
   }

   public float width(Font font) {
      if (this.widthFont != font) {
         this.widthFont = font;
         this.width = font.getTextWidth(this.character);
      }

      return this.width;
   }
}
