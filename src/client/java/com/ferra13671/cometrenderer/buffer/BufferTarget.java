package com.ferra13671.cometrenderer.buffer;

import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.STABLE, since = "1.7.1")
public enum BufferTarget {
   ARRAY_BUFFER(34962),
   ELEMENT_ARRAY_BUFFER(34963),
   PIXEL_PACK_BUFFER(35051),
   PIXEL_UNPACK_BUFFER(35052),
   TRANSFORM_FEEDBACK_BUFFER(35982),
   UNIFORM_BUFFER(35345),
   TEXTURE_BUFFER(35882),
   COPY_READ_BUFFER(36662),
   COPY_WRITE_BUFFER(36663),
   DRAW_INDIRECT_BUFFER(36671),
   ATOMIC_COUNTER_BUFFER(37568),
   DISPATCH_INDIRECT_BUFFER(37102),
   SHADER_STORAGE_BUFFER(37074),
   PARAMETER_BUFFER_ARB(33006);

   public final int glId;

   @Generated
   BufferTarget(final int glId) {
      this.glId = glId;
   }
}
