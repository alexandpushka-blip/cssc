package tech.templar.util.render;
import tech.templar.util.text.TextWidthCache;
import tech.templar.render.core.Color;
import tech.templar.render.Font;
import tech.templar.base.setting.TextSizeKey;

import com.ferra13671.gltextureutils.GLTexture;
import com.ferra13671.gltextureutils.TextureFiltering;
import com.ferra13671.gltextureutils.TextureWrapping;
import com.ferra13671.gltextureutils.loader.TextureLoader;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.TextLayout;
import java.awt.image.BufferedImage;

public final class Oldest {
   public final TextLayout layout;
   public final int left;
   public final int top;
   public final int width;
   public final int height;
   public final float inkCenter;
   public GLTexture texture;

   public Oldest(TextSizeKey key) {
      java.awt.Font font = new java.awt.Font("Dialog", 0, key.size());
      if (font.canDisplayUpTo(key.text()) >= 0) {
         if (TextWidthCache.systemFonts == null) {
            TextWidthCache.systemFonts = GraphicsEnvironment.getLocalGraphicsEnvironment().getAllFonts();
         }

         for (java.awt.Font candidate : TextWidthCache.systemFonts) {
            if (candidate.canDisplayUpTo(key.text()) < 0) {
               font = candidate.deriveFont((float)key.size());
               break;
            }
         }
      }

      this.layout = new TextLayout(key.text(), font, TextWidthCache.CONTEXT);
      Rectangle bounds = this.layout.getPixelBounds(TextWidthCache.CONTEXT, 0.0F, 0.0F);
      this.left = Math.min(0, bounds.x);
      this.top = Math.min(-((int)Math.ceil(this.layout.getAscent())), bounds.y);
      this.width = Math.max(1, Math.max((int)Math.ceil(this.layout.getAdvance()), bounds.x + bounds.width) - this.left);
      this.height = Math.max(1, Math.max((int)Math.ceil(this.layout.getDescent() + this.layout.getLeading()), bounds.y + bounds.height) - this.top);
      this.inkCenter = bounds.y - this.top + bounds.height / 2.0F;
   }

   public GLTexture texture() {
      if (this.texture == null) {
         BufferedImage image = new BufferedImage(this.width, this.height, 2);
         Graphics2D graphics = image.createGraphics();

         try {
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            graphics.setColor(java.awt.Color.WHITE);
            this.layout.draw(graphics, -this.left, -this.top);
         } finally {
            graphics.dispose();
         }

         this.texture = TextureLoader.BUFFERED_IMAGE
            .createTextureBuilder()
            .name("Settings Unicode label " + TextWidthCache.nextTextureId++)
            .info(image)
            .filtering(TextureFiltering.DEFAULT)
            .wrapping(TextureWrapping.DEFAULT)
            .build();
      }

      return this.texture;
   }
}
