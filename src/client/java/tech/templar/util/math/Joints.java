package tech.templar.util.math;

import java.nio.IntBuffer;
import java.util.Objects;

public final class Joints {
   public final IntBuffer data;

   public Joints(int[] values) {
      this.data = IntBuffer.wrap((int[])Objects.requireNonNull(values, "values").clone()).asReadOnlyBuffer();
   }

   public int size() {
      return this.data.limit();
   }

   public int get(int index) {
      return this.data.get(index);
   }

   public IntBuffer buffer() {
      return this.data.asReadOnlyBuffer();
   }

   public int[] copy() {
      int[] copy = new int[this.size()];
      this.buffer().get(copy);
      return copy;
   }
}
