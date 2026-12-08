package tech.templar.util.text;
import tech.templar.render.Font;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;

public record InkBound(float x, float y, float width, float height) {

   public static InkBound measure(java.awt.Font font, char symbol, boolean antiAliasing) {
      BufferedImage image = new BufferedImage(1, 1, 2);
      Graphics2D graphics = image.createGraphics();

      try {
         if (antiAliasing) {
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
         }

         graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
         graphics.setFont(font);
         FontRenderContext context = graphics.getFontRenderContext();
         GlyphVector glyph = font.createGlyphVector(context, new char[]{symbol});
         Rectangle bounds = glyph.getPixelBounds(context, 0.0F, graphics.getFontMetrics().getAscent());
         return new InkBound(bounds.x, bounds.y, bounds.width, bounds.height);
      } finally {
         graphics.dispose();
      }
   }

   public float centeredX(float center) {
      return center - this.x - this.width / 2.0F;
   }

   public float centeredY(float center) {
      return center - this.y - this.height / 2.0F;
   }
}
