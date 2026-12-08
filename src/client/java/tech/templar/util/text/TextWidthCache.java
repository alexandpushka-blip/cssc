package tech.templar.util.text;
import tech.templar.util.render.Center;
import tech.templar.util.render.Iterator;
import tech.templar.util.render.Oldest;
import tech.templar.render.core.Color;
import tech.templar.render.Batch;
import tech.templar.render.Font;
import tech.templar.render.RectColors;
import tech.templar.base.setting.TextSizeKey;

import com.ferra13671.gltextureutils.atlas.TextureBorder;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;

public final class TextWidthCache {
   public static final int LIMIT = 256;
   public static final FontRenderContext CONTEXT = new FontRenderContext(null, true, true);
   public static final Map<TextSizeKey, Oldest> cache = new LinkedHashMap<>(32, 0.75F, true);
   public static final Map<Center, Float> centers = new LinkedHashMap<>(32, 0.75F, true);
   public static java.awt.Font[] systemFonts;
   public static long nextTextureId;

   public static boolean needed(Font font, String text) {
      return !text.isEmpty() && font.getFont().canDisplayUpTo(text) >= 0;
   }

   public static Oldest label(Font font, String text) {
      TextSizeKey key = new TextSizeKey(text, font.getFont().getSize());
      Oldest label = cache.get(key);
      if (label == null) {
         label = new Oldest(key);
         if (cache.size() >= 256) {
            java.util.Iterator<Oldest> iterator = cache.values().iterator();
            Oldest oldest = iterator.next();
            iterator.remove();
            if (oldest.texture != null) {
               oldest.texture.delete();
            }
         }

         cache.put(key, label);
      }

      return label;
   }

   public static float width(Font font, String text) {
      return needed(font, text) ? label(font, text).width : font.getTextWidth(text);
   }

   public static float inkCenter(Font font, String text) {
      if (text.isEmpty()) {
         return 0.0F;
      }

      if (needed(font, text)) {
         return label(font, text).inkCenter;
      }

      Center key = new Center(font.getFont(), text);
      Float center = centers.get(key);
      if (center != null) {
         return center;
      }

      Graphics2D graphics = new BufferedImage(1, 1, 2).createGraphics();

      try {
         graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
         graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
         Rectangle ink = font.getFont().createGlyphVector(graphics.getFontRenderContext(), text).getPixelBounds(graphics.getFontRenderContext(), 0.0F, 0.0F);
         center = graphics.getFontMetrics(font.getFont()).getAscent() + ink.y + ink.height / 2.0F;
      } finally {
         graphics.dispose();
      }

      if (centers.size() >= 256) {
         java.util.Iterator<Center> iterator = centers.keySet().iterator();
         iterator.next();
         iterator.remove();
      }

      centers.put(key, center);
      return center;
   }

   public static void draw(Font font, String text, float x, float y, int argb, float maxWidth, float fadeWidth) {
      Oldest label = label(font, text);
      x = Math.round(x);
      y = Math.round(y);
      float visible = maxWidth > 0.0F ? Math.min(label.width, maxWidth) : label.width;
      Color color = Color.ofRGBA(argb).multiplyWhite();

      try (Batch batch = new Batch()) {
         batch.setTexture(label.texture());
         if (visible < label.width) {
            float fadeStart = Math.max(0.0F, visible - fadeWidth);
            if (fadeStart > 0.0F) {
               batch.rectSizedColorUv(x, y, fadeStart, label.height, color, 0.0F, 0.0F, fadeStart / label.width, 1.0F);
            }

            batch.rectSized(
               x + fadeStart,
               y,
               visible - fadeStart,
               label.height,
               RectColors.horizontalGradient(color, Color.ofRGBA(argb & 16777215)),
               new TextureBorder(fadeStart / label.width, 0.0F, visible / label.width, 1.0F)
            );
         } else {
            batch.rectSizedColorUv(x, y, visible, label.height, color, 0.0F, 0.0F, 1.0F, 1.0F);
         }

         batch.build().tryDraw();
      }
   }
}
