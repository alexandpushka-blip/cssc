package tech.templar.util.math;

import java.nio.FloatBuffer;
import java.util.Objects;

public final class Weights {
   public final FloatBuffer data;

   public Weights(float[] values) {
      this.data = FloatBuffer.wrap((float[])Objects.requireNonNull(values, "values").clone()).asReadOnlyBuffer();
   }

   public int size() {
      return this.data.limit();
   }

   public float get(int index) {
      return this.data.get(index);
   }

   public FloatBuffer buffer() {
      return this.data.asReadOnlyBuffer();
   }

   public float[] copy() {
      float[] copy = new float[this.size()];
      this.buffer().get(copy);
      return copy;
   }
}
