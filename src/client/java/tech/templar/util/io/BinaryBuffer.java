package tech.templar.util.io;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;

public final class BinaryBuffer {
   public final ByteBuffer data;

   public BinaryBuffer(byte[] values) {
      this.data = ByteBuffer.wrap((byte[])Objects.requireNonNull(values, "values").clone()).asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN);
   }

   public int size() {
      return this.data.limit();
   }

   public ByteBuffer buffer() {
      return this.data.asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN);
   }

   public byte[] copy() {
      byte[] copy = new byte[this.size()];
      this.buffer().get(copy);
      return copy;
   }
}
