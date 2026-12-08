package tech.templar.util.render;

import java.util.Arrays;
import org.joml.Quaternionf;

public record Channel(int node, String path, String interpolation, float[] times, float[] values) {

   public float duration() {
      return this.times[this.times.length - 1];
   }

   public float[] sample(float time) {
      if (!Float.isFinite(time)) {
         throw new IllegalArgumentException("Animation time must be finite");
      }

      int width = this.path.equals("rotation") ? 4 : 3;
      if (this.times.length != 1 && !(time <= this.times[0])) {
         int last = this.times.length - 1;
         if (time >= this.times[last]) {
            return this.valueAt(last, width);
         }

         int low = 0;
         int high = last;

         while (low + 1 < high) {
            int middle = low + high >>> 1;
            if (time < this.times[middle]) {
               high = middle;
            } else {
               low = middle;
            }
         }

         if (this.interpolation.equals("STEP")) {
            return this.valueAt(low, width);
         }

         float span = this.times[high] - this.times[low];
         float t = (time - this.times[low]) / span;
         float[] result = new float[width];
         if (this.interpolation.equals("CUBICSPLINE")) {
            float t2 = t * t;
            float t3 = t2 * t;
            float h00 = 2.0F * t3 - 3.0F * t2 + 1.0F;
            float h10 = t3 - 2.0F * t2 + t;
            float h01 = -2.0F * t3 + 3.0F * t2;
            float h11 = t3 - t2;

            for (int c = 0; c < width; c++) {
               result[c] = h00 * this.valueAt(low, width)[c]
                  + h10 * span * this.tangentAt(low, width, 2)[c]
                  + h01 * this.valueAt(high, width)[c]
                  + h11 * span * this.tangentAt(high, width, 0)[c];
            }
         } else if (this.path.equals("rotation")) {
            Quaternionf a = new Quaternionf(this.valueAt(low, width)[0], this.valueAt(low, width)[1], this.valueAt(low, width)[2], this.valueAt(low, width)[3]);
            Quaternionf b = new Quaternionf(
               this.valueAt(high, width)[0], this.valueAt(high, width)[1], this.valueAt(high, width)[2], this.valueAt(high, width)[3]
            );
            a.slerp(b, t).normalize();
            result[0] = a.x;
            result[1] = a.y;
            result[2] = a.z;
            result[3] = a.w;
         } else {
            float[] a = this.valueAt(low, width);
            float[] b = this.valueAt(high, width);

            for (int c = 0; c < width; c++) {
               result[c] = a[c] + (b[c] - a[c]) * t;
            }
         }

         if (this.interpolation.equals("CUBICSPLINE") && this.path.equals("rotation")) {
            Quaternionf q = new Quaternionf(result[0], result[1], result[2], result[3]);
            if (q.lengthSquared() > 1.0E-12F) {
               q.normalize();
            }

            result[0] = q.x;
            result[1] = q.y;
            result[2] = q.z;
            result[3] = q.w;
         }

         return result;
      } else {
         return this.valueAt(0, width);
      }
   }

   public float[] valueAt(int key, int width) {
      int stride = this.interpolation.equals("CUBICSPLINE") ? width * 3 : width;
      int offset = key * stride + (this.interpolation.equals("CUBICSPLINE") ? width : 0);
      float[] result = Arrays.copyOfRange(this.values, offset, offset + width);
      if (this.path.equals("rotation")) {
         Quaternionf q = new Quaternionf(result[0], result[1], result[2], result[3]).normalize();
         result[0] = q.x;
         result[1] = q.y;
         result[2] = q.z;
         result[3] = q.w;
      }

      return result;
   }

   public float[] tangentAt(int key, int width, int part) {
      int offset = key * width * 3 + part * width;
      return Arrays.copyOfRange(this.values, offset, offset + width);
   }
}
