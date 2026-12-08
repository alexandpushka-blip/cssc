package tech.templar.render;
import tech.templar.util.math.Joints;
import tech.templar.util.math.Weights;

import java.util.Objects;

public record RiggedSkin(String name, int skeletonRoot, Joints joints, Weights inverseBindMatrices) {

   public RiggedSkin {
      name = Objects.requireNonNull(name, "name");
      if (skeletonRoot < -1) {
         throw new IllegalArgumentException("Invalid skeleton root");
      }

      Objects.requireNonNull(joints, "joints");
      Objects.requireNonNull(inverseBindMatrices, "inverseBindMatrices");
   }
}
