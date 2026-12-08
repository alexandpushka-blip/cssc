package tech.templar.render;

import lombok.Generated;

@Generated
public class FontFace {
   @Generated
   public java.awt.Font font;
   @Generated
   public boolean glyphsInMap$set;
   @Generated
   public int glyphsInMap$value;
   @Generated
   public boolean antiAliasing$set;
   @Generated
   public boolean antiAliasing$value;
   @Generated
   public boolean smoothFiltering$set;
   @Generated
   public boolean smoothFiltering$value;
   @Generated
   public int fontSize;
   @Generated
   public FontType fontType;

   @Generated
   public FontFace font(java.awt.Font font) {
      this.font = font;
      return this;
   }

   @Generated
   public FontFace glyphsInMap(int glyphsInMap) {
      this.glyphsInMap$value = glyphsInMap;
      this.glyphsInMap$set = true;
      return this;
   }

   @Generated
   public FontFace antiAliasing(boolean antiAliasing) {
      this.antiAliasing$value = antiAliasing;
      this.antiAliasing$set = true;
      return this;
   }

   @Generated
   public FontFace smoothFiltering(boolean smoothFiltering) {
      this.smoothFiltering$value = smoothFiltering;
      this.smoothFiltering$set = true;
      return this;
   }

   @Generated
   public FontFace fontSize(int fontSize) {
      this.fontSize = fontSize;
      return this;
   }

   @Generated
   public FontFace fontType(FontType fontType) {
      this.fontType = fontType;
      return this;
   }

   @Generated
   public FontInfo build() {
      int glyphsInMap$value = this.glyphsInMap$value;
      if (!this.glyphsInMap$set) {
         glyphsInMap$value = FontInfo.$default$glyphsInMap();
      }

      boolean antiAliasing$value = this.antiAliasing$value;
      if (!this.antiAliasing$set) {
         antiAliasing$value = FontInfo.$default$antiAliasing();
      }

      boolean smoothFiltering$value = this.smoothFiltering$value;
      if (!this.smoothFiltering$set) {
         smoothFiltering$value = FontInfo.$default$smoothFiltering();
      }

      return new FontInfo(this.font, glyphsInMap$value, antiAliasing$value, smoothFiltering$value, this.fontSize, this.fontType);
   }

   @Generated
   @Override
   public String toString() {
      return "FontInfo.FontInfoBuilder(font="
         + this.font
         + ", glyphsInMap$value="
         + this.glyphsInMap$value
         + ", antiAliasing$value="
         + this.antiAliasing$value
         + ", smoothFiltering$value="
         + this.smoothFiltering$value
         + ", fontSize="
         + this.fontSize
         + ", fontType="
         + this.fontType
         + ")";
   }
}
