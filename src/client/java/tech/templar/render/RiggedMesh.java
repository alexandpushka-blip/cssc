package tech.templar.render;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.zip.GZIPInputStream;

public final class RiggedMesh {
   public static final int BONES = 10;
   public static final int VERTEX_FLOATS = 18;
   public final float[] pivots;
   public final float[] hands;
   public final float[] vertices;
   public final int[] indices;

   public RiggedMesh(float[] pivots, float[] hands, float[] vertices, int[] indices) {
      this.pivots = pivots;
      this.hands = hands;
      this.vertices = vertices;
      this.indices = indices;
   }

   public static RiggedMesh read(InputStream stream) throws IOException {
      try (DataInputStream in = new DataInputStream(new GZIPInputStream(stream))) {
         if (in.readInt() != 1246776626) {
            throw new IOException("Unsupported imported mesh version");
         }

         float[] pivots = floats(in, 30);
         float[] hands = floats(in, 6);
         int count = count(in, 200000);
         float[] vertices = floats(in, Math.multiplyExact(count, 18));

         for (int v = 0; v < count; v++) {
            float sum = 0.0F;

            for (int b = 0; b < 10; b++) {
               float weight = vertices[v * 18 + 8 + b];
               if (weight < 0.0F || weight > 1.0F) {
                  throw new IOException("Invalid skin weight");
               }

               sum += weight;
            }

            if (Math.abs(sum - 1.0F) > 0.001F) {
               throw new IOException("Unnormalized skin weights");
            }
         }

         int[] indices = new int[count(in, 600000)];
         if (indices.length % 3 != 0) {
            throw new IOException("Incomplete triangle");
         }

         for (int i = 0; i < indices.length; i++) {
            indices[i] = in.readInt();
            if (indices[i] < 0 || indices[i] >= count) {
               throw new IOException("Invalid vertex index");
            }
         }

         if (in.read() != -1) {
            throw new IOException("Unexpected mesh data");
         } else {
            return new RiggedMesh(pivots, hands, vertices, indices);
         }
      }
   }

   public static int count(DataInputStream in, int max) throws IOException {
      int value = in.readInt();
      if (value > 0 && value <= max) {
         return value;
      } else {
         throw new IOException("Invalid mesh size: " + value);
      }
   }

   public static float[] floats(DataInputStream in, int count) throws IOException {
      float[] result = new float[count];

      for (int i = 0; i < count; i++) {
         result[i] = in.readFloat();
         if (!Float.isFinite(result[i])) {
            throw new IOException("Non-finite mesh coordinate");
         }
      }

      return result;
   }

   public float[] posedPivots(float[][] angles, float bodyOffsetY) {
      float[] offsets = new float[30];
      offsets[4] = bodyOffsetY;
      return this.posedPivots(angles, offsets);
   }

   public float[] posedPivots(float[][] angles, float[] offsets) {
      if (offsets.length != 30) {
         throw new IllegalArgumentException("Invalid joint offsets");
      }

      float[][] rotations = rotations(angles);
      float[][] global = composedRotations(rotations);
      float[] targets = (float[])this.pivots.clone();

      for (int bone = 0; bone < 6; bone++) {
         int p = bone * 3;
         targets[p] += offsets[p];
         targets[p + 1] = targets[p + 1] + offsets[p + 1];
         targets[p + 2] = targets[p + 2] + offsets[p + 2];
      }

      int[] parent = parents();

      for (int bone : new int[]{6, 7, 8, 9}) {
         if (parent[bone] >= 0) {
            int p = bone * 3;
            int ancestor = parent[bone] * 3;
            transformPoint(
               global[parent[bone]],
               this.pivots[p] - this.pivots[ancestor],
               this.pivots[p + 1] - this.pivots[ancestor + 1],
               this.pivots[p + 2] - this.pivots[ancestor + 2],
               targets,
               p
            );
            targets[p] += targets[ancestor];
            targets[p + 1] = targets[p + 1] + targets[ancestor + 1];
            targets[p + 2] = targets[p + 2] + targets[ancestor + 2];
         }
      }

      return targets;
   }

   public float[] pose(float[][] angles, float bodyOffsetY) {
      float[] offsets = new float[30];
      offsets[4] = bodyOffsetY;
      return this.pose(angles, offsets);
   }

   public float[] pose(float[][] angles, float[] offsets) {
      float[][] globalRotation = composedRotations(rotations(angles));
      float[] targets = this.posedPivots(angles, offsets);
      float[] result = new float[this.vertexCount() * 6];

      for (int v = 0; v < this.vertexCount(); v++) {
         int source = v * 18;
         int target = v * 6;

         for (int bone = 0; bone < 10; bone++) {
            float weight = this.vertices[source + 8 + bone];
            if (weight != 0.0F) {
               int pivot = bone * 3;
               float x = this.vertices[source] - this.pivots[pivot];
               float y = this.vertices[source + 1] - this.pivots[pivot + 1];
               float z = this.vertices[source + 2] - this.pivots[pivot + 2];
               float[] rotation = globalRotation[bone];
               float px = rotation[0] * x + rotation[1] * y + rotation[2] * z + targets[pivot];
               float py = rotation[3] * x + rotation[4] * y + rotation[5] * z + targets[pivot + 1];
               float pz = rotation[6] * x + rotation[7] * y + rotation[8] * z + targets[pivot + 2];
               float nx = rotation[0] * this.vertices[source + 3] + rotation[1] * this.vertices[source + 4] + rotation[2] * this.vertices[source + 5];
               float ny = rotation[3] * this.vertices[source + 3] + rotation[4] * this.vertices[source + 4] + rotation[5] * this.vertices[source + 5];
               float nz = rotation[6] * this.vertices[source + 3] + rotation[7] * this.vertices[source + 4] + rotation[8] * this.vertices[source + 5];
               result[target] += px * weight;
               result[target + 1] = result[target + 1] + py * weight;
               result[target + 2] = result[target + 2] + pz * weight;
               result[target + 3] = result[target + 3] + nx * weight;
               result[target + 4] = result[target + 4] + ny * weight;
               result[target + 5] = result[target + 5] + nz * weight;
            }
         }

         float length = (float)Math.sqrt(
            result[target + 3] * result[target + 3] + result[target + 4] * result[target + 4] + result[target + 5] * result[target + 5]
         );
         if (length > 1.0E-12F) {
            for (int axis = 3; axis < 6; axis++) {
               result[target + axis] = result[target + axis] / length;
            }
         }
      }

      return result;
   }

   public ArmMesh firstPersonArm(boolean left, float[][] angles, float bodyOffsetY) {
      float[] offsets = new float[30];
      offsets[4] = bodyOffsetY;
      return this.firstPersonArm(left, angles, offsets);
   }

   public ArmMesh firstPersonArm(boolean left, float[][] angles, float[] offsets) {
      int bone = left ? 2 : 3;
      float[] posed = this.pose(angles, offsets);
      float[] currentPivots = this.posedPivots(angles, offsets);
      int pivot = bone * 3;
      float[][] globalRotations = composedRotations(rotations(angles));
      float[] rotation = globalRotations[bone];

      for (int vertex = 0; vertex < this.vertexCount(); vertex++) {
         int at = vertex * 6;
         float x = posed[at] - currentPivots[pivot];
         float y = posed[at + 1] - currentPivots[pivot + 1];
         float z = posed[at + 2] - currentPivots[pivot + 2];
         float nx = posed[at + 3];
         float ny = posed[at + 4];
         float nz = posed[at + 5];
         posed[at] = rotation[0] * x + rotation[3] * y + rotation[6] * z;
         posed[at + 1] = rotation[1] * x + rotation[4] * y + rotation[7] * z;
         posed[at + 2] = rotation[2] * x + rotation[5] * y + rotation[8] * z;
         posed[at + 3] = rotation[0] * nx + rotation[3] * ny + rotation[6] * nz;
         posed[at + 4] = rotation[1] * nx + rotation[4] * ny + rotation[7] * nz;
         posed[at + 5] = rotation[2] * nx + rotation[5] * ny + rotation[8] * nz;
      }

      int[] selected = new int[this.indices.length];
      int count = 0;

      for (int triangle = 0; triangle < this.indices.length; triangle += 3) {
         float weight = this.vertices[this.indices[triangle] * 18 + 8 + bone]
            + this.vertices[this.indices[triangle + 1] * 18 + 8 + bone]
            + this.vertices[this.indices[triangle + 2] * 18 + 8 + bone];
         if (weight >= 0.45F) {
            for (int corner = 0; corner < 3; corner++) {
               selected[count++] = this.indices[triangle + corner];
            }
         }
      }

      return new ArmMesh(posed, Arrays.copyOf(selected, count));
   }

   public static int[] parents() {
      return new int[]{-1, -1, -1, -1, -1, -1, 4, 5, 6, 7};
   }

   public static float[][] rotations(float[][] angles) {
      float[][] rotations = new float[10][];

      for (int i = 0; i < 10; i++) {
         rotations[i] = rotation(angles[i]);
      }

      return rotations;
   }

   public static float[][] composedRotations(float[][] local) {
      float[][] result = new float[10][];
      int[] parent = parents();

      for (int i : new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9}) {
         result[i] = parent[i] < 0 ? local[i] : multiply(result[parent[i]], local[i]);
      }

      return result;
   }

   public static float[] multiply(float[] a, float[] b) {
      float[] c = new float[9];

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 3; col++) {
            c[row * 3 + col] = a[row * 3] * b[col] + a[row * 3 + 1] * b[3 + col] + a[row * 3 + 2] * b[6 + col];
         }
      }

      return c;
   }

   public static void transformPoint(float[] r, float x, float y, float z, float[] out, int at) {
      out[at] = r[0] * x + r[1] * y + r[2] * z;
      out[at + 1] = r[3] * x + r[4] * y + r[5] * z;
      out[at + 2] = r[6] * x + r[7] * y + r[8] * z;
   }

   public static float[] rotation(float[] angles) {
      double x = angles[0];
      double y = angles[1];
      double z = angles[2];
      float sx = (float)Math.sin(x);
      float cx = (float)Math.cos(x);
      float sy = (float)Math.sin(y);
      float cy = (float)Math.cos(y);
      float sz = (float)Math.sin(z);
      float cz = (float)Math.cos(z);
      return new float[]{
         cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx, sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx, -sy, cy * sx, cy * cx
      };
   }

   public int vertexCount() {
      return this.vertices.length / 18;
   }
}
