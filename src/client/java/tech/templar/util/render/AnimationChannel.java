package tech.templar.util.render;
import tech.templar.util.math.Interpolation;
import tech.templar.util.math.Weights;
import tech.templar.util.world.Property;

import java.util.Objects;

public record AnimationChannel(int node, Property target, Interpolation interpolation, Weights times, Weights values, int components) {

   public AnimationChannel(int node, Property target, Interpolation interpolation, Weights times, Weights values, int components) {
      if (node >= -1 && components >= 1) {
         Objects.requireNonNull(target, "target");
         Objects.requireNonNull(interpolation, "interpolation");
         Objects.requireNonNull(times, "times");
         Objects.requireNonNull(values, "values");
         this.node = node;
         this.target = target;
         this.interpolation = interpolation;
         this.times = times;
         this.values = values;
         this.components = components;
      } else {
         throw new IllegalArgumentException("Invalid animation channel");
      }
   }
}
