package tech.templar.render;

import lombok.Generated;

public class FontInfo {
   public final java.awt.Font font;
   public int glyphsInMap;
   public boolean antiAliasing;
   public boolean smoothFiltering;
   public final int fontSize;
   public final FontType fontType;

   @Generated
   public static int $default$glyphsInMap() {
      return 500;
   }

   @Generated
   public static boolean $default$antiAliasing() {
      return true;
   }

   @Generated
   public static boolean $default$smoothFiltering() {
      return true;
   }

   @Generated
   public FontInfo(java.awt.Font font, int glyphsInMap, boolean antiAliasing, boolean smoothFiltering, int fontSize, FontType fontType) {
      this.font = font;
      this.glyphsInMap = glyphsInMap;
      this.antiAliasing = antiAliasing;
      this.smoothFiltering = smoothFiltering;
      this.fontSize = fontSize;
      this.fontType = fontType;
   }

   @Generated
   public static FontFace builder() {
      return new FontFace();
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

   @Generated
   public int getFontSize() {
      return this.fontSize;
   }

   @Generated
   public FontType getFontType() {
      return this.fontType;
   }
}
