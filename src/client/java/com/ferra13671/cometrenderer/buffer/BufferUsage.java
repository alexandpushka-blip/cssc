package com.ferra13671.cometrenderer.buffer;

import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.STABLE, since = "1.7.1")
public enum BufferUsage {
   STREAM_DRAW(35040),
   STATIC_DRAW(35044),
   DYNAMIC_DRAW(35048),
   STREAM_READ(35041),
   STATIC_READ(35045),
   DYNAMIC_READ(35049),
   STREAM_COPY(35042),
   STATIC_COPY(35046),
   DYNAMIC_COPY(35050);

   public final int glId;

   @Generated
   BufferUsage(final int glId) {
      this.glId = glId;
   }
}
