package tech.templar.world;
import tech.templar.util.math.Weights;

import java.util.Map;

public record MorphTarget(Map<String, Weights> attributes) {

   public MorphTarget {
      attributes = Map.copyOf(attributes);
   }
}
