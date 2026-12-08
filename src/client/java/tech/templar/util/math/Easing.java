package tech.templar.util.math;
import tech.templar.render.DoubleTransform;

public enum Easing {
   LINEAR(x -> x),
   EASE_IN_QUAD(x -> x * x),
   EASE_OUT_QUAD(x -> 1.0 - (1.0 - x) * (1.0 - x)),
   EASE_IN_OUT_QUAD(x -> x < 0.5 ? 2.0 * x * x : 1.0 - Math.pow(-2.0 * x + 2.0, 2.0) / 2.0),
   EASE_IN_CUBIC(x -> x * x * x),
   EASE_OUT_CUBIC(x -> 1.0 - Math.pow(1.0 - x, 3.0)),
   EASE_IN_OUT_CUBIC(x -> x < 0.5 ? 4.0 * x * x * x : 1.0 - Math.pow(-2.0 * x + 2.0, 3.0) / 2.0),
   EASE_IN_QUART(x -> x * x * x * x),
   EASE_OUT_QUART(x -> 1.0 - Math.pow(1.0 - x, 4.0)),
   EASE_IN_OUT_QUART(x -> x < 0.5 ? 8.0 * x * x * x * x : 1.0 - Math.pow(-2.0 * x + 2.0, 4.0) / 2.0),
   EASE_IN_EXPO(x -> x == 0.0 ? 0.0 : Math.pow(2.0, 10.0 * x - 10.0)),
   EASE_OUT_EXPO(x -> x == 1.0 ? 1.0 : 1.0 - Math.pow(2.0, -10.0 * x)),
   EASE_IN_OUT_EXPO(x -> x == 0.0 ? 0.0 : (x == 1.0 ? 1.0 : (x < 0.5 ? Math.pow(2.0, 20.0 * x - 10.0) / 2.0 : (2.0 - Math.pow(2.0, -20.0 * x + 10.0)) / 2.0))),
   EASE_IN_BACK(x -> {
      double c1 = 1.70158;
      double c3 = c1 + 1.0;
      return c3 * x * x * x - c1 * x * x;
   }),
   EASE_OUT_BACK(x -> {
      double c1 = 1.70158;
      double c3 = c1 + 1.0;
      return 1.0 + c3 * Math.pow(x - 1.0, 3.0) + c1 * Math.pow(x - 1.0, 2.0);
   }),
   EASE_IN_OUT_BACK(
      x -> {
         double c1 = 1.70158;
         double c2 = c1 * 1.525;
         return x < 0.5
            ? Math.pow(2.0 * x, 2.0) * ((c2 + 1.0) * 2.0 * x - c2) / 2.0
            : (Math.pow(2.0 * x - 2.0, 2.0) * ((c2 + 1.0) * (x * 2.0 - 2.0) + c2) + 2.0) / 2.0;
      }
   ),
   EASE_OUT_ELASTIC(x -> {
      double c4 = Math.PI * 2.0 / 3.0;
      return x == 0.0 ? 0.0 : (x == 1.0 ? 1.0 : Math.pow(2.0, -10.0 * x) * Math.sin((x * 10.0 - 0.75) * c4) + 1.0);
   }),
   EASE_IN_SINE(x -> 1.0 - Math.cos(x * Math.PI / 2.0)),
   EASE_OUT_SINE(x -> Math.sin(x * Math.PI / 2.0));

   public final DoubleTransform function;

   Easing(DoubleTransform function) {
      this.function = function;
   }

   public double apply(double t) {
      return this.function.apply(t);
   }
}
