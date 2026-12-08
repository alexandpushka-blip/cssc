package com.ferra13671.cometrenderer.utils;

import java.nio.ByteBuffer;
import java.util.function.BiConsumer;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.4")
public enum IndexType {
   SHORT(2, 5123, (buffer, index) -> buffer.putShort(index.shortValue())),
   INT(4, 5125, (buffer, index) -> buffer.putInt(index.intValue()));

   public final int bytes;
   public final int glId;
   public final BiConsumer<ByteBuffer, Number> putConsumer;

   public static IndexType best(int indexCount) {
      return indexCount < 32767 ? SHORT : INT;
   }

   @Generated
   IndexType(final int bytes, final int glId, final BiConsumer<ByteBuffer, Number> putConsumer) {
      this.bytes = bytes;
      this.glId = glId;
      this.putConsumer = putConsumer;
   }
}
