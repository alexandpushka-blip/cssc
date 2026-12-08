package tech.templar.base.setting;

public final class HandsGlowState {
   public float brightness = Float.NaN;
   public int color1;
   public int color2;
   public int outlineColor;
   public int width = -1;
   public int height = -1;
   public float outlineThickness = Float.NaN;
   public boolean outlineEnabled;

   public void set(float brightness, int color1, int color2, int outlineColor, int width, int height, float outlineThickness, boolean outlineEnabled) {
      this.brightness = brightness;
      this.color1 = color1;
      this.color2 = color2;
      this.outlineColor = outlineColor;
      this.width = width;
      this.height = height;
      this.outlineThickness = outlineThickness;
      this.outlineEnabled = outlineEnabled;
   }

   public void reset() {
      this.brightness = Float.NaN;
      this.width = -1;
      this.height = -1;
      this.outlineThickness = Float.NaN;
   }

   public boolean matches(float brightness, int color1, int color2, int outlineColor, int width, int height, float outlineThickness, boolean outlineEnabled) {
      return Float.compare(this.brightness, brightness) == 0
         && this.color1 == color1
         && this.color2 == color2
         && this.outlineColor == outlineColor
         && this.width == width
         && this.height == height
         && Float.compare(this.outlineThickness, outlineThickness) == 0
         && this.outlineEnabled == outlineEnabled;
   }
}
