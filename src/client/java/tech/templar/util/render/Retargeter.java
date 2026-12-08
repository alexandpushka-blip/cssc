package tech.templar.util.render;
import tech.templar.render.Pose;

import java.util.Locale;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Retargeter {
   public final Pose pose;
   public final int[] parents;
   public final Matrix4f[] neutralLocal;
   public final Quaternionf[] neutralRotation;

   public Retargeter(Pose pose, int[] parents, int[][] armChains) {
      this.pose = pose;
      this.parents = (int[])parents.clone();
      pose.reset();

      for (int[] chain : armChains) {
         if (chain.length != 3) {
            throw new IllegalArgumentException("An arm needs shoulder, elbow and wrist");
         }

         this.alignDown(chain[0], chain[1]);
         this.alignDown(chain[1], chain[2]);
      }

      this.neutralLocal = new Matrix4f[parents.length];
      this.neutralRotation = new Quaternionf[parents.length];

      for (int node = 0; node < parents.length; node++) {
         this.neutralLocal[node] = pose.local(node);
         this.neutralRotation[node] = pose.global(node).getUnnormalizedRotation(new Quaternionf()).normalize();
      }
   }

   public void alignDown(int joint, int child) {
      if (joint >= 0 && child >= 0) {
         Vector3f direction = this.pose.position(child).sub(this.pose.position(joint));
         if (!(direction.lengthSquared() < 1.0E-12F)) {
            this.pose.rotateWorld(joint, new Quaternionf().rotationTo(direction.normalize(), new Vector3f(0.0F, -1.0F, 0.0F)));
         }
      }
   }

   public void reset() {
      for (int node = 0; node < this.neutralLocal.length; node++) {
         this.pose.setLocal(node, this.neutralLocal[node]);
      }
   }

   public static int segmentScore(String rawName, boolean left, String... segments) {
      String name = rawName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
      if (!name.contains("twist") && !name.contains("extra") && !name.contains("armor") && !name.contains("attach") && !name.contains("ik")) {
         String side = left ? "l" : "r";
         String word = left ? "left" : "right";

         for (String segment : segments) {
            if ((!segment.equals("arm") || !name.contains("lower") && !name.contains("fore")) && (!segment.equals("leg") || !name.contains("lower"))) {
               if (name.equals(segment + side) || name.equals(word + segment)) {
                  return 6;
               }

               if (name.endsWith(word + segment) || name.endsWith(side + segment) || name.endsWith(segment + side)) {
                  return 4;
               }
            }
         }

         return 0;
      } else {
         return 0;
      }
   }

   public void rotate(int node, float x, float y, float z) {
      if (node >= 0) {
         Quaternionf rotation = new Quaternionf().rotationZYX(z, y, x);
         rotation.y = -rotation.y;
         rotation.z = -rotation.z;
         int parent = this.parents[node];
         if (parent >= 0) {
            Quaternionf basis = this.neutralRotation[parent];
            rotation = new Quaternionf(basis).invert().mul(rotation).mul(basis).normalize();
         }

         this.pose.rotateLocal(node, rotation);
      }
   }

   public void translate(int node, Vector3f modelOffset) {
      if (node >= 0) {
         Vector3f offset = new Vector3f(modelOffset);
         if (this.parents[node] >= 0) {
            this.pose.global(this.parents[node]).invert().transformDirection(offset);
         }

         this.pose.translateLocal(node, offset.x, offset.y, offset.z);
      }
   }

   public Matrix4f attachment(int node) {
      Matrix4f global = this.pose.global(node);
      Quaternionf delta = global.getUnnormalizedRotation(new Quaternionf()).normalize().mul(new Quaternionf(this.neutralRotation[node]).invert());
      return new Matrix4f().translationRotateScale(global.getTranslation(new Vector3f()), delta, new Vector3f(1.0F));
   }

   public static Matrix4f modelToMinecraft() {
      return modelToMinecraft(1.0F);
   }

   public static Matrix4f modelToMinecraft(float scale) {
      if (Float.isFinite(scale) && !(scale <= 0.0F)) {
         return new Matrix4f().translation(0.0F, 1.501F, 0.0F).scale(scale).mul(modelAxes());
      } else {
         throw new IllegalArgumentException("Invalid model scale");
      }
   }

   public static Matrix4f modelAxes() {
      return new Matrix4f().scaling(1.0F, -1.0F, -1.0F);
   }
}
