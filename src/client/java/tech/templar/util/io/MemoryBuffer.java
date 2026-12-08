package tech.templar.util.io;
import tech.templar.util.math.Joints;
import tech.templar.util.math.Weights;
import tech.templar.world.MorphTarget;

import java.util.List;
import java.util.Objects;

public record MemoryBuffer(
   int node,
   int material,
   int vertexCount,
   Joints indices,
   Weights positions,
   Weights normals,
   Weights tangents,
   Weights texCoords,
   Weights colors,
   Joints joints,
   Weights weights,
   int influences,
   List<MorphTarget> morphTargets
) {

   public MemoryBuffer(
      int node,
      int material,
      int vertexCount,
      Joints indices,
      Weights positions,
      Weights normals,
      Weights tangents,
      Weights texCoords,
      Weights colors,
      Joints joints,
      Weights weights,
      int influences,
      List<MorphTarget> morphTargets
   ) {
      if (node >= 0 && material >= -1 && vertexCount >= 0 && influences >= 0) {
         Objects.requireNonNull(indices, "indices");
         Objects.requireNonNull(positions, "positions");
         Objects.requireNonNull(normals, "normals");
         Objects.requireNonNull(tangents, "tangents");
         Objects.requireNonNull(texCoords, "texCoords");
         Objects.requireNonNull(colors, "colors");
         Objects.requireNonNull(joints, "joints");
         Objects.requireNonNull(weights, "weights");
         morphTargets = List.copyOf(morphTargets);
         this.node = node;
         this.material = material;
         this.vertexCount = vertexCount;
         this.indices = indices;
         this.positions = positions;
         this.normals = normals;
         this.tangents = tangents;
         this.texCoords = texCoords;
         this.colors = colors;
         this.joints = joints;
         this.weights = weights;
         this.influences = influences;
         this.morphTargets = morphTargets;
      } else {
         throw new IllegalArgumentException("Invalid primitive metadata");
      }
   }

   public long memoryBytes() {
      long bytes = this.indices.size() * 4;
      bytes += (this.positions.size() + this.normals.size() + this.tangents.size() + this.texCoords.size() + this.colors.size() + this.weights.size()) * 4L;
      bytes += this.joints.size() * 4L;

      for (MorphTarget target : this.morphTargets) {
         for (Weights value : target.attributes().values()) {
            bytes += value.size() * 4L;
         }
      }

      return bytes;
   }
}
