package tech.templar.render;

import tech.templar.render.core.Color;
import tech.templar.util.text.InkBound;

/**
 * Templar "T" brand mark, traced into a TTF glyph so it is rasterised
 * at the exact UI size instead of being scaled as a bitmap texture.
 */
public final class BrandLogo {
   public static final char GLYPH = 'T';
   public static final float HEIGHT = 22.0F;

   private BrandLogo() {
   }

   public static Font font(int size) {
      return FontRegistry.templarLogo(size);
   }

   private static Font fitted(float height) {
      int size = Math.max(6, Math.round(height));
      Font font = font(size);
      InkBound ink = font.getGlyphInkBounds(GLYPH);
      if (ink.height() > 0.5F) {
         int fitted = Math.max(6, Math.round(size * size / ink.height()));
         if (fitted != size) {
            font = font(fitted);
         }
      }

      return font;
   }

   public static float width(float height) {
      Font font = fitted(height);
      InkBound ink = font.getGlyphInkBounds(GLYPH);
      return ink.width();
   }

   /** Draws the mark with its ink box top-left at {@code (x, y)}; returns the ink width. */
   public static float draw(float x, float y, float height, Color color) {
      Font font = fitted(height);
      InkBound ink = font.getGlyphInkBounds(GLYPH);
      UiTextBatch.text(font, GLYPH, x - ink.x(), y - ink.y(), color);
      return ink.width();
   }
}
