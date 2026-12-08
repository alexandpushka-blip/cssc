package tech.templar.render;

import tech.templar.render.core.Color;
import tech.templar.util.text.InkBound;

/**
 * Magnifier glyph traced into a TTF (same pipeline as {@link BrandLogo}), so the
 * ClickGUI search icon stays sharp instead of being scaled as a bitmap texture.
 */
public final class SearchGlyph {
   public static final char GLYPH = 'S';

   private SearchGlyph() {
   }

   public static Font font(int size) {
      return FontRegistry.templarSearch(size);
   }

   private static Font fitted(float size) {
      int requested = Math.max(6, Math.round(size));
      Font font = font(requested);
      InkBound ink = font.getGlyphInkBounds(GLYPH);
      float bound = Math.max(ink.height(), ink.width());
      if (bound > 0.5F) {
         int adjusted = Math.max(6, Math.round(requested * requested / bound));
         if (adjusted != requested) {
            font = font(adjusted);
         }
      }

      return font;
   }

   public static float width(float size) {
      Font font = fitted(size);
      return Math.max(font.getGlyphInkBounds(GLYPH).width(), font.getGlyphInkBounds(GLYPH).height());
   }

   /** Draws the glyph with its ink box centred on {@code (cx, cy)}. */
   public static void draw(float cx, float cy, float size, Color color) {
      Font font = fitted(size);
      InkBound ink = font.getGlyphInkBounds(GLYPH);
      UiTextBatch.text(
         font,
         GLYPH,
         cx - ink.width() * 0.5F - ink.x(),
         cy - ink.height() * 0.5F - ink.y(),
         color
      );
   }
}
