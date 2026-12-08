package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.util.text.FormattedText;
import tech.templar.util.text.Glyph;
import tech.templar.util.text.GlyphMap;
import tech.templar.util.text.InkBound;
import tech.templar.util.text.Widths;

import com.ferra13671.gltextureutils.Pair;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import lombok.Generated;
import net.minecraft.network.chat.Component;

public class Font {
   public final java.awt.Font font;
   public final int glyphsInMap;
   public final boolean antiAliasing;
   public final boolean smoothFiltering;
   public final GlyphMap[] glyphMaps;
   public final Widths widths = new Widths();
   public float digitWidth = -1.0F;
   public final Map<Character, InkBound> inkBounds = new HashMap<>();

   public Font(FontInfo fontInfo) {
      this.font = fontInfo.getFont().deriveFont(fontInfo.getFontType().id, fontInfo.getFontSize());
      this.glyphsInMap = fontInfo.getGlyphsInMap();
      if (this.glyphsInMap >= 1 && this.glyphsInMap <= 65536) {
         this.glyphMaps = new GlyphMap[(65535 + this.glyphsInMap) / this.glyphsInMap];
         this.antiAliasing = fontInfo.isAntiAliasing();
         this.smoothFiltering = fontInfo.isSmoothFiltering();
      } else {
         throw new IllegalArgumentException("Glyph page size must be in 1..65536");
      }
   }

   public Glyph getGlyph(char _char) {
      int page = _char / this.glyphsInMap;
      GlyphMap glyphMap = this.glyphMaps[page];
      if (glyphMap == null) {
         glyphMap = new GlyphMap(this, page * this.glyphsInMap);
         this.glyphMaps[page] = glyphMap;
      }

      return glyphMap.getGlyph(_char);
   }

   public InkBound getGlyphInkBounds(char symbol) {
      return this.inkBounds.computeIfAbsent(symbol, key -> InkBound.measure(this.font, key, this.antiAliasing));
   }

   public InkBound getTextInkBounds(String value) {
      float advance = 0.0F;
      float minX = Float.POSITIVE_INFINITY;
      float minY = Float.POSITIVE_INFINITY;
      float maxX = Float.NEGATIVE_INFINITY;
      float maxY = Float.NEGATIVE_INFINITY;

      for (char symbol : value.toCharArray()) {
         InkBound bounds = this.getGlyphInkBounds(symbol);
         if (bounds.width() > 0.0F && bounds.height() > 0.0F) {
            minX = Math.min(minX, advance + bounds.x());
            minY = Math.min(minY, bounds.y());
            maxX = Math.max(maxX, advance + bounds.x() + bounds.width());
            maxY = Math.max(maxY, bounds.y() + bounds.height());
         }

         advance += this.getGlyph(symbol).width();
      }

      return Float.isFinite(minX) ? new InkBound(minX, minY, maxX - minX, maxY - minY) : new InkBound(0.0F, 0.0F, 0.0F, 0.0F);
   }

   public float getTextHeight() {
      return this.getGlyph('|').height();
   }

   public float getTextHeight(String s) {
      int lines = 1;

      for (int i = 0; i < s.length(); i++) {
         if (s.charAt(i) == '\n') {
            lines++;
         }
      }

      return this.getTextHeight() * lines;
   }

   public float getTextWidth(String s) {
      if (s.length() != 1) {
         float cached = this.widths.get(s);
         if (!Float.isNaN(cached)) {
            return cached;
         }

         float maxW = 0.0F;
         float w = 0.0F;
         boolean listenFormat = false;

         for (int i = 0; i < s.length(); i++) {
            char character = s.charAt(i);
            if (character == 167) {
               listenFormat = true;
            } else if (listenFormat) {
               listenFormat = false;
            } else if (character == '\n') {
               maxW = Math.max(maxW, w);
               w = 0.0F;
            } else {
               w += this.getGlyph(character).width();
            }
         }

         float width = Math.max(maxW, w);
         this.widths.put(s, width);
         return width;
      } else {
         char character = s.charAt(0);
         return character != 167 && character != '\n' ? this.getGlyph(character).width() : 0.0F;
      }
   }

   public float getDigitWidth() {
      if (this.digitWidth < 0.0F) {
         this.digitWidth = 0.0F;

         for (char digit = '0'; digit <= '9'; digit++) {
            this.digitWidth = Math.max(this.digitWidth, this.getGlyph(digit).width());
         }
      }

      return this.digitWidth;
   }

   public float getTextWidth(Component component) {
      return this.getTextWidth(new FormattedText(component));
   }

   public float getTextWidth(FormattedText text) {
      float maxW = 0.0F;
      float w = 0.0F;

      for (Pair<Supplier<Color>, char[]> component : text.getComponents()) {
         for (char _char : (char[])component.getRight()) {
            if (_char == '\n') {
               maxW = Math.max(maxW, w);
               w = 0.0F;
            } else {
               w += this.getGlyph(_char).width();
            }
         }
      }

      return Math.max(maxW, w);
   }

   @Generated
   public java.awt.Font getFont() {
      return this.font;
   }

   @Generated
   public int getGlyphsInMap() {
      return this.glyphsInMap;
   }

   @Generated
   public boolean isAntiAliasing() {
      return this.antiAliasing;
   }

   @Generated
   public boolean isSmoothFiltering() {
      return this.smoothFiltering;
   }
}
