package tech.templar.render.core;

import lombok.Generated;
import org.joml.Vector4f;

public class Color {
   public float[] color;
   public static float globalAlpha = 1.0F;

   public Color(float[] color) {
      this.color = color;
   }

   public static void globalAlpha(float globalAlpha) {
      Color.globalAlpha = globalAlpha;
   }

   public static float getGlobalAlpha() {
      return globalAlpha;
   }

   public Color multiply(Color colorUtils) {
      return of(
         this.color[0] * colorUtils.getColor()[0],
         this.color[1] * colorUtils.getColor()[1],
         this.color[2] * colorUtils.getColor()[2],
         this.color[3] * colorUtils.getColor()[3]
      );
   }

   public Color multiplyWhite() {
      return globalAlpha == 1.0F ? this : of(this.color[0], this.color[1], this.color[2], this.color[3] * globalAlpha);
   }

   public Vector4f toVector4f() {
      return new Vector4f(this.color[0], this.color[1], this.color[2], this.color[3]);
   }

   public static Color of(java.awt.Color color) {
      return of(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha());
   }

   public static Color of(int red, int green, int blue, int alpha) {
      return of(red / 255.0F, green / 255.0F, blue / 255.0F, alpha / 255.0F * globalAlpha);
   }

   public static Color of(float red, float green, float blue, float alpha) {
      return new Color(new float[]{red, green, blue, alpha});
   }

   public static Color of(float red, float green, float blue, double alpha) {
      return new Color(new float[]{red / 255.0F, green / 255.0F, blue / 255.0F, (float)(alpha / 255.0) * globalAlpha});
   }

   public static Color ofRGBA(int rgba) {
      return new Color(new float[]{(rgba >> 16 & 0xFF) / 255.0F, (rgba >> 8 & 0xFF) / 255.0F, (rgba & 0xFF) / 255.0F, (rgba >>> 24) / 255.0F * globalAlpha});
   }

   public static Color ofRGB(int rgb) {
      return new Color(new float[]{(rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, 1.0F});
   }

   public static Color darker(Color color, float factor) {
      factor = Math.max(0.0F, factor);
      return of(color.getColor()[0] * factor, color.getColor()[1] * factor, color.getColor()[2] * factor, color.getColor()[3]);
   }

   public static Color interpolateColors(Color color1, Color color2, float amount) {
      amount = Math.min(1.0F, Math.max(0.0F, amount));
      float[] color1RGBA = color1.getColor();
      float[] color2RGBA = color2.getColor();
      int r = interpolate(Math.round(color1RGBA[0] * 255.0F), Math.round(color2RGBA[0] * 255.0F), amount);
      int g = interpolate(Math.round(color1RGBA[1] * 255.0F), Math.round(color2RGBA[1] * 255.0F), amount);
      int b = interpolate(Math.round(color1RGBA[2] * 255.0F), Math.round(color2RGBA[2] * 255.0F), amount);
      int a = interpolate(Math.round(color1RGBA[3] * 255.0F), Math.round(color2RGBA[3] * 255.0F), amount);
      return of(r / 255.0F, g / 255.0F, b / 255.0F, a / 255.0F);
   }

   public static Color interpolateColors(Color color1, Color color2, double amount) {
      amount = Math.min(1.0, Math.max(0.0, amount));
      float[] color1RGBA = color1.getColor();
      float[] color2RGBA = color2.getColor();
      int r = interpolate(Math.round(color1RGBA[0] * 255.0F), Math.round(color2RGBA[0] * 255.0F), (float)amount);
      int g = interpolate(Math.round(color1RGBA[1] * 255.0F), Math.round(color2RGBA[1] * 255.0F), (float)amount);
      int b = interpolate(Math.round(color1RGBA[2] * 255.0F), Math.round(color2RGBA[2] * 255.0F), (float)amount);
      int a = interpolate(Math.round(color1RGBA[3] * 255.0F), Math.round(color2RGBA[3] * 255.0F), (float)amount);
      return of(r / 255.0F, g / 255.0F, b / 255.0F, a / 255.0F);
   }

   public Color gradient(int speed, int index, Color... colors) {
      int angle = (int)((System.currentTimeMillis() / speed + index) % 360L);
      angle = (angle > 180 ? 360 - angle : angle) + 180;
      int colorIndex = (int)(angle / 360.0F * colors.length);
      if (colorIndex == colors.length) {
         colorIndex--;
      }

      Color color1 = colors[colorIndex];
      Color color2 = colors[colorIndex == colors.length - 1 ? 0 : colorIndex + 1];
      return this.interpolate(color1, color2, angle / 360.0F * colors.length - colorIndex);
   }

   public Color interpolate(Color color1, Color color2, float amount) {
      return interpolateColors(color1, color2, amount);
   }

   public static int interpolate(int a, int b, float v) {
      return (int)(a + (b - a) * v);
   }

   public static int rgbaToHex(int red, int green, int blue, int alpha) {
      return alpha << 24 | red << 16 | green << 8 | blue;
   }

   public static int[] hexToRGBA(Color color) {
      return new int[]{
         Math.round(color.getColor()[0] * 255.0F),
         Math.round(color.getColor()[1] * 255.0F),
         Math.round(color.getColor()[2] * 255.0F),
         Math.round(color.getColor()[3] * 255.0F)
      };
   }

   @Generated
   public float[] getColor() {
      return this.color;
   }
}
