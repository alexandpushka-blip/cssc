package tech.templar.base.setting;
import tech.templar.render.core.Mesh;
import tech.templar.render.Pose;
import tech.templar.render.RiggedSkin;
import tech.templar.render.Skin;
import tech.templar.util.io.Asset;
import tech.templar.util.misc.Node;

import java.util.Objects;

public final class RigBinding {
   public final Asset asset;
   public final float[][] local;
   public final float[][] global;

   public RigBinding(Asset asset, float[][] matrices) {
      Objects.requireNonNull(asset, "asset");
      this.asset = asset;
      if (matrices.length != asset.nodes().size()) {
         throw new IllegalArgumentException("Pose node count mismatch");
      }

      this.local = new float[matrices.length][];
      this.global = new float[matrices.length][];
      byte[] state = new byte[matrices.length];

      for (int node = 0; node < matrices.length; node++) {
         float[] matrix = Objects.requireNonNull(matrices[node], "local matrix");
         if (matrix.length != 16) {
            throw new IllegalArgumentException("Node matrix must have 16 values");
         }

         for (float value : matrix) {
            if (!Float.isFinite(value)) {
               throw new IllegalArgumentException("Node matrix must be finite");
            }
         }

         this.local[node] = (float[])matrix.clone();
      }

      for (int node = 0; node < this.local.length; node++) {
         this.resolveGlobal(asset, node, state);
      }
   }

   public static RigBinding bind(Asset asset) {
      float[][] matrices = new float[asset.nodes().size()][];

      for (int i = 0; i < matrices.length; i++) {
         matrices[i] = asset.nodes().get(i).localMatrix().copy();
      }

      return new RigBinding(asset, matrices);
   }

   public int nodeCount() {
      return this.local.length;
   }

   public float[] localMatrix(int node) {
      return (float[])this.local[node].clone();
   }

   public float[] globalMatrix(int node) {
      return (float[])this.global[node].clone();
   }

   public float[][] skinMatrices(int skinIndex, int meshNode) {
      if (skinIndex < 0 || skinIndex >= this.asset.skins().size()) {
         throw new IndexOutOfBoundsException("skin=" + skinIndex);
      }

      if (meshNode >= 0 && meshNode < this.global.length) {
         RiggedSkin skin = this.asset.skins().get(skinIndex);
         float[] inverseMesh = inverse(this.global[meshNode]);
         float[][] matrices = new float[skin.joints().size()][16];

         for (int i = 0; i < matrices.length; i++) {
            int joint = skin.joints().get(i);
            if (joint < 0 || joint >= this.global.length) {
               throw new IllegalArgumentException("Skin joint index out of range");
            }

            float[] inverseBind = new float[16];

            for (int j = 0; j < 16; j++) {
               inverseBind[j] = skin.inverseBindMatrices().get(i * 16 + j);
            }

            matrices[i] = multiply(multiply(inverseMesh, this.global[joint]), inverseBind);
         }

         return matrices;
      } else {
         throw new IndexOutOfBoundsException("meshNode=" + meshNode);
      }
   }

   public RigBinding withLocalMatrix(int node, float[] matrix) {
      if (node >= 0 && node < this.local.length) {
         float[][] next = new float[this.local.length][];

         for (int i = 0; i < this.local.length; i++) {
            next[i] = this.local[i];
         }

         next[node] = (float[])matrix.clone();
         return new RigBinding(this.asset, next);
      } else {
         throw new IndexOutOfBoundsException("node=" + node);
      }
   }

   public void resolveGlobal(Asset asset, int node, byte[] state) {
      if (state[node] != 2) {
         if (state[node] == 1) {
            throw new IllegalArgumentException("Cyclic pose hierarchy");
         }

         state[node] = 1;
         int parent = asset.nodes().get(node).parent();
         if (parent < 0) {
            this.global[node] = (float[])this.local[node].clone();
         } else {
            if (parent >= this.local.length) {
               throw new IllegalArgumentException("Pose parent index out of range");
            }

            this.resolveGlobal(asset, parent, state);
            this.global[node] = multiply(this.global[parent], this.local[node]);
         }

         state[node] = 2;
      }
   }

   public static float[] multiply(float[] left, float[] right) {
      float[] result = new float[16];

      for (int column = 0; column < 4; column++) {
         for (int row = 0; row < 4; row++) {
            float value = 0.0F;

            for (int k = 0; k < 4; k++) {
               value += left[k * 4 + row] * right[column * 4 + k];
            }

            result[column * 4 + row] = value;
         }
      }

      return result;
   }

   public static float[] inverse(float[] matrix) {
      double[][] augmented = new double[4][8];

      for (int row = 0; row < 4; row++) {
         for (int column = 0; column < 4; column++) {
            augmented[row][column] = matrix[column * 4 + row];
         }

         augmented[row][4 + row] = 1.0;
      }

      for (int column = 0; column < 4; column++) {
         int pivot = column;

         for (int row = column + 1; row < 4; row++) {
            if (Math.abs(augmented[row][column]) > Math.abs(augmented[pivot][column])) {
               pivot = row;
            }
         }

         if (Math.abs(augmented[pivot][column]) < 1.0E-12) {
            throw new IllegalArgumentException("Mesh transform is singular");
         }

         double[] swap = augmented[column];
         augmented[column] = augmented[pivot];
         augmented[pivot] = swap;
         double divisor = augmented[column][column];

         for (int i = 0; i < 8; i++) {
            augmented[column][i] = augmented[column][i] / divisor;
         }

         for (int row = 0; row < 4; row++) {
            if (row != column) {
               double factor = augmented[row][column];

               for (int i = 0; i < 8; i++) {
                  augmented[row][i] = augmented[row][i] - factor * augmented[column][i];
               }
            }
         }
      }

      float[] result = new float[16];

      for (int row = 0; row < 4; row++) {
         for (int column = 0; column < 4; column++) {
            result[column * 4 + row] = (float)augmented[row][4 + column];
         }
      }

      return result;
   }
}
