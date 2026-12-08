package tech.templar.render;
import tech.templar.render.core.Color;

public record RectColors(Color x1y1Color, Color x1y2Color, Color x2y2Color, Color x2y1Color) {

   public static RectColors oneColor(Color color) {
      return new RectColors(color, color, color, color);
   }

   public static RectColors horizontalGradient(Color left, Color right) {
      return new RectColors(left, left, right, right);
   }

   public static RectColors verticalGradient(Color up, Color down) {
      return new RectColors(up, down, down, up);
   }
}
