package tech.templar.render;
import tech.templar.util.render.Animation;
import tech.templar.util.render.Channel;

import java.util.Arrays;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Pose {
   public final int[] parents;
   public final Matrix4f[] bindLocal;
   public final Matrix4f[] local;
   public final Matrix4f[] global;
   public final int[] order;
   public boolean dirty = true;

   public Pose(int[] parents, Matrix4f[] bindLocal) {
      if (parents.length == bindLocal.length && parents.length != 0) {
         this.parents = (int[])parents.clone();
         this.bindLocal = new Matrix4f[parents.length];
         this.local = new Matrix4f[parents.length];
         this.global = new Matrix4f[parents.length];
         this.order = new int[parents.length];

         for (int i = 0; i < parents.length; i++) {
            if (parents[i] < -1 || parents[i] >= parents.length || parents[i] == i) {
               throw new IllegalArgumentException("Invalid parent node");
            }

            this.bindLocal[i] = new Matrix4f(bindLocal[i]);
            this.local[i] = new Matrix4f(bindLocal[i]);
            this.global[i] = new Matrix4f();
         }

         int[] child = new int[parents.length];
         int[] next = new int[parents.length];
         Arrays.fill(child, -1);
         int ordered = 0;

         for (int i = 0; i < parents.length; i++) {
            if (parents[i] < 0) {
               this.order[ordered++] = i;
            } else {
               next[i] = child[parents[i]];
               child[parents[i]] = i;
            }
         }

         for (int i = 0; i < ordered; i++) {
            for (int node = child[this.order[i]]; node >= 0; node = next[node]) {
               this.order[ordered++] = node;
            }
         }

         if (ordered != parents.length) {
            throw new IllegalArgumentException("Cyclic skeleton hierarchy");
         }

         this.updateGlobals();
      } else {
         throw new IllegalArgumentException("Inconsistent skeleton");
      }
   }

   public void reset() {
      for (int i = 0; i < this.local.length; i++) {
         this.local[i].set(this.bindLocal[i]);
      }

      this.dirty = true;
   }

   public void applyAnimation(Clip clip, float timeSeconds) {
      this.applyAnimation(null, 0.0F, clip, timeSeconds, 1.0F);
   }

   public void applyAnimation(Clip from, float fromTime, Clip to, float toTime, float blend) {
      if (Float.isFinite(blend) && Float.isFinite(fromTime) && Float.isFinite(toTime)) {
         PoseSnapshot a = this.sample(from, fromTime);
         PoseSnapshot b = this.sample(to, toTime);
         float amount = Math.max(0.0F, Math.min(1.0F, blend));

         for (int node = 0; node < this.local.length; node++) {
            if (!a.animated()[node] && !b.animated()[node]) {
               this.local[node].set(this.bindLocal[node]);
            } else {
               Vector3f translation = new Vector3f(a.nodes()[node].translation()).lerp(b.nodes()[node].translation(), amount);
               Vector3f scale = new Vector3f(a.nodes()[node].scale()).lerp(b.nodes()[node].scale(), amount);
               Quaternionf rotation = new Quaternionf(a.nodes()[node].rotation()).slerp(b.nodes()[node].rotation(), amount).normalize();
               this.local[node].translationRotateScale(translation, rotation, scale);
            }
         }

         this.dirty = true;
      } else {
         throw new IllegalArgumentException("Animation time and blend must be finite");
      }
   }

   public PoseSnapshot sample(Clip clip, float timeSeconds) {
      float time = clip == null ? 0.0F : Math.max(0.0F, Math.min(clip.duration(), timeSeconds));
      NodeTransform[] result = new NodeTransform[this.local.length];
      boolean[] animated = new boolean[this.local.length];

      for (int node = 0; node < result.length; node++) {
         Matrix4f bind = this.bindLocal[node];
         result[node] = new NodeTransform(
            bind.getTranslation(new Vector3f()), bind.getUnnormalizedRotation(new Quaternionf()).normalize(), bind.getScale(new Vector3f())
         );
      }

      if (clip != null) {
         for (Channel channel : clip.channels()) {
            NodeTransform transform;
            float[] value;
            label42: {
               label41: {
                  transform = result[channel.node()];
                  animated[channel.node()] = true;
                  value = channel.sample(time);
                  String text = channel.path();
                  byte data = -1;
                  switch (text.hashCode()) {
                     case -1840647503:
                        if (text.equals("translation")) {
                           boolean flag = false;
                           break label42;
                        }
                        break;
                     case -40300674:
                        if (text.equals("rotation")) {
                           boolean localFlag = true;
                           break label41;
                        }
                        break;
                     case 109250890:
                        if (text.equals("scale")) {
                           data = 2;
                        }
                  }

                  switch (data) {
                     case 0:
                        break label42;
                     case 1:
                        break;
                     case 2:
                        transform.scale().set(value[0], value[1], value[2]);
                        continue;
                     default:
                        throw new IllegalArgumentException("Unsupported animation path: " + channel.path());
                  }
               }

               transform.rotation().set(value[0], value[1], value[2], value[3]).normalize();
               continue;
            }

            transform.translation().set(value[0], value[1], value[2]);
         }
      }

      return new PoseSnapshot(result, animated);
   }

   public void setLocal(int node, Matrix4f transform) {
      this.local[node].set(transform);
      this.dirty = true;
   }

   public void rotateLocal(int node, Quaternionf delta) {
      Vector3f translation = this.local[node].getTranslation(new Vector3f());
      Matrix4f aroundPivot = new Matrix4f().translation(translation).rotate(delta).translate(-translation.x, -translation.y, -translation.z);
      aroundPivot.mul(this.local[node], this.local[node]);
      this.dirty = true;
   }

   public void translateLocal(int node, float x, float y, float z) {
      Vector3f translation = this.local[node].getTranslation(new Vector3f()).add(x, y, z);
      this.local[node].setTranslation(translation);
      this.dirty = true;
   }

   public Matrix4f global(int node) {
      this.updateGlobals();
      return new Matrix4f(this.global[node]);
   }

   public Matrix4f local(int node) {
      return new Matrix4f(this.local[node]);
   }

   public Vector3f position(int node) {
      this.updateGlobals();
      return this.global[node].getTranslation(new Vector3f());
   }

   public void updateGlobals() {
      if (this.dirty) {
         for (int node : this.order) {
            if (this.parents[node] < 0) {
               this.global[node].set(this.local[node]);
            } else {
               this.global[this.parents[node]].mul(this.local[node], this.global[node]);
            }
         }

         this.dirty = false;
      }
   }

   public void rotateWorld(int node, Quaternionf rotation) {
      this.updateGlobals();
      Vector3f pivot = this.position(node);
      Matrix4f moved = new Matrix4f().translation(pivot).rotate(rotation).translate(-pivot.x, -pivot.y, -pivot.z).mul(this.global[node]);
      if (this.parents[node] < 0) {
         this.local[node].set(moved);
      } else {
         new Matrix4f(this.global[this.parents[node]]).invert().mul(moved, this.local[node]);
      }

      this.dirty = true;
   }

   public void aim(int joint, int end, Vector3f target) {
      Vector3f origin = this.position(joint);
      Vector3f from = this.position(end).sub(origin);
      Vector3f to = new Vector3f(target).sub(origin);
      if (!(from.lengthSquared() < 1.0E-12F) && !(to.lengthSquared() < 1.0E-12F)) {
         this.rotateWorld(joint, new Quaternionf().rotationTo(from.normalize(), to.normalize()));
      }
   }

   public void solveTwoBone(int upper, int middle, int end, Vector3f target, Vector3f pole) {
      Vector3f root = this.position(upper);
      Vector3f bend = this.position(middle);
      Vector3f tip = this.position(end);
      float first = root.distance(bend);
      float second = bend.distance(tip);
      if (!(first < 1.0E-6F) && !(second < 1.0E-6F)) {
         Vector3f direction = new Vector3f(target).sub(root);
         float requested = direction.length();
         if (requested < 1.0E-6F) {
            direction.set(tip).sub(root);
         }

         if (direction.lengthSquared() < 1.0E-12F) {
            direction.set(0.0F, -1.0F, 0.0F);
         }

         direction.normalize();
         float epsilon = Math.min(first, second) * 1.0E-4F;
         float distance = Math.max(Math.abs(first - second) + epsilon, Math.min(first + second - epsilon, requested));
         Vector3f sideways = new Vector3f(pole).sub(root);
         sideways.fma(-sideways.dot(direction), direction);
         if (sideways.lengthSquared() < 1.0E-12F) {
            sideways.set(Math.abs(direction.y) < 0.9F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(0.0F, 0.0F, 1.0F));
            sideways.fma(-sideways.dot(direction), direction);
         }

         sideways.normalize();
         float along = (first * first - second * second + distance * distance) / (2.0F * distance);
         float height = (float)Math.sqrt(Math.max(0.0F, first * first - along * along));
         Vector3f goalBend = new Vector3f(root).fma(along, direction).fma(height, sideways);
         Vector3f goalEnd = new Vector3f(root).fma(distance, direction);
         this.aim(upper, middle, goalBend);
         this.aim(middle, end, goalEnd);
      }
   }

   public float[] skin(int[] skinNodes, Matrix4f[] inverseBind, float[] positions, float[] normals, int[] joints, float[] weights, int influences) {
      if (skinNodes.length == inverseBind.length
         && positions.length == normals.length
         && positions.length % 3 == 0
         && influences >= 1
         && joints.length == positions.length / 3 * influences
         && joints.length == weights.length) {
         this.updateGlobals();
         Matrix4f[] matrices = new Matrix4f[skinNodes.length];
         Matrix3f[] normalMatrices = new Matrix3f[skinNodes.length];

         for (int i = 0; i < skinNodes.length; i++) {
            matrices[i] = this.global[skinNodes[i]].mul(inverseBind[i], new Matrix4f());
            normalMatrices[i] = new Matrix3f(matrices[i]).invert().transpose();
         }

         float[] result = new float[positions.length * 2];
         Vector3f source = new Vector3f();
         Vector3f normal = new Vector3f();
         Vector3f p = new Vector3f();
         Vector3f n = new Vector3f();

         for (int v = 0; v < positions.length / 3; v++) {
            source.set(positions[v * 3], positions[v * 3 + 1], positions[v * 3 + 2]);
            normal.set(normals[v * 3], normals[v * 3 + 1], normals[v * 3 + 2]);

            for (int influence = 0; influence < influences; influence++) {
               int index = v * influences + influence;
               float weight = weights[index];
               if (weight != 0.0F) {
                  int joint = joints[index];
                  if (joint < 0 || joint >= matrices.length || !Float.isFinite(weight) || weight < 0.0F) {
                     throw new IllegalArgumentException("Invalid skin influence");
                  }

                  matrices[joint].transformPosition(source, p);
                  normalMatrices[joint].transform(normal, n);
                  result[v * 6] = result[v * 6] + p.x * weight;
                  result[v * 6 + 1] = result[v * 6 + 1] + p.y * weight;
                  result[v * 6 + 2] = result[v * 6 + 2] + p.z * weight;
                  result[v * 6 + 3] = result[v * 6 + 3] + n.x * weight;
                  result[v * 6 + 4] = result[v * 6 + 4] + n.y * weight;
                  result[v * 6 + 5] = result[v * 6 + 5] + n.z * weight;
               }
            }

            n.set(result[v * 6 + 3], result[v * 6 + 4], result[v * 6 + 5]);
            if (n.lengthSquared() > 1.0E-12F) {
               n.normalize();
            }

            result[v * 6 + 3] = n.x;
            result[v * 6 + 4] = n.y;
            result[v * 6 + 5] = n.z;
         }

         return result;
      } else {
         throw new IllegalArgumentException("Inconsistent skinned primitive");
      }
   }
}
