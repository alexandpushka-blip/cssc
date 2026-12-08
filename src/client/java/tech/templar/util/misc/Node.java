package tech.templar.util.misc;
import tech.templar.util.math.Weights;

import java.util.Objects;

public record Node(String name, int parent, Weights localMatrix, int mesh, int skin, Weights weights) {

   public Node(String name, int parent, Weights localMatrix, int mesh, int skin, Weights weights) {
      name = Objects.requireNonNull(name, "name");
      if (parent >= -1 && mesh >= -1 && skin >= -1) {
         Objects.requireNonNull(localMatrix, "localMatrix");
         Objects.requireNonNull(weights, "weights");
         this.name = name;
         this.parent = parent;
         this.localMatrix = localMatrix;
         this.mesh = mesh;
         this.skin = skin;
         this.weights = weights;
      } else {
         throw new IllegalArgumentException("Invalid node reference");
      }
   }
}
