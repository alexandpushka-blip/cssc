package tech.templar.util.text;
import tech.templar.render.Font;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.gltextureutils.GLTexture;
import com.ferra13671.gltextureutils.TextureFiltering;
import com.ferra13671.gltextureutils.TextureWrapping;
import com.ferra13671.gltextureutils.atlas.TextureBorder;
import com.ferra13671.gltextureutils.loader.TextureLoader;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.Closeable;
import lombok.Generated;

public class GlyphMap implements Closeable {
   public static final int CHARS_STEP = 2;
   public final Font font;
   public final int index;
   public Glyph[] glyphs;
   public GLTexture texture;

   public GlyphMap(Font font, int index) {
      this.font = font;
      this.index = index;
      int size = this.minimalSize();
      this.generate(size, size);
   }

   private int minimalSize() {
      BufferedImage probe = new BufferedImage(1, 1, 2);
      Graphics2D graphics = probe.createGraphics();
      graphics.setFont(this.font.getFont());
      FontMetrics metrics = graphics.getFontMetrics();
      float charsHeight = metrics.getAscent() + metrics.getDescent();

      for (int size = 256; size < 8192; size *= 2) {
         float xStep = 0.0F;
         float yStep = 0.0F;
         boolean fits = true;

         for (int i = 0; i < this.font.getGlyphsInMap(); i++) {
            float charWidth = metrics.charWidth((char)(this.index + i));
            if (xStep + charWidth + CHARS_STEP > size) {
               yStep += charsHeight + CHARS_STEP;
               xStep = 0.0F;
            }

            if (yStep + charsHeight > size) {
               fits = false;
               break;
            }

            xStep += charWidth + CHARS_STEP;
         }

         if (fits) {
            graphics.dispose();
            return size;
         }
      }

      graphics.dispose();
      return 8192;
   }

   public void generate(int width, int height) {
      Glyph[] glyphs = new Glyph[this.font.getGlyphsInMap()];
      BufferedImage bufferedImage = new BufferedImage(width, height, 2);
      Graphics2D graphics = bufferedImage.createGraphics();
      if (this.font.isAntiAliasing()) {
         graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      }

      graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
      graphics.setFont(this.font.getFont());
      FontMetrics fontMetrics = graphics.getFontMetrics();
      float xStep = 0.0F;
      float yStep = 0.0F;
      float charsHeight = fontMetrics.getAscent() + fontMetrics.getDescent();

      for (int i = 0; i < this.font.getGlyphsInMap(); i++) {
         char _char = (char)(this.index + i);
         String s = Character.toString(_char);
         float charWidth = fontMetrics.charWidth(_char);
         if (xStep + charWidth + 2.0F > width) {
            yStep += charsHeight + 2.0F;
            xStep = 0.0F;
         }

         if (yStep + charsHeight > height) {
            CometRenderer.getLogger()
               .log(
                  String.format(
                     "GlyphMap requires a texture with sizes greater than %sx%s. The texture size has been changed to %sx%s.",
                     width,
                     height,
                     width * 2,
                     height * 2
                  )
               );
            graphics.dispose();
            this.generate(width * 2, height * 2);
            return;
         }

         graphics.drawString(s, xStep, yStep + fontMetrics.getAscent());
         Glyph glyph = new Glyph(
            _char, new TextureBorder(xStep / width, yStep / height, (xStep + charWidth) / width, (yStep + charsHeight) / height), charWidth, charsHeight, this
         );
         glyphs[i] = glyph;
         xStep += charWidth + 2.0F;
      }

      this.glyphs = glyphs;
      this.texture = TextureLoader.BUFFERED_IMAGE
         .createTextureBuilder()
         .name(String.format("GlyphMap[%s, %s]", this.font.getFont().getName(), this.index))
         .info(bufferedImage)
         .filtering(this.font.isSmoothFiltering() ? TextureFiltering.SMOOTH : TextureFiltering.DEFAULT)
         .wrapping(TextureWrapping.DEFAULT)
         .build();
   }

   public Glyph getGlyph(char _char) {
      int offset = _char - this.index;
      return offset >= 0 && offset < this.glyphs.length ? this.glyphs[offset] : null;
   }

   @Override
   public void close() {
      this.texture.delete();
   }

   @Generated
   public Font getFont() {
      return this.font;
   }

   @Generated
   public int getIndex() {
      return this.index;
   }

   @Generated
   public GLTexture getTexture() {
      return this.texture;
   }
}
