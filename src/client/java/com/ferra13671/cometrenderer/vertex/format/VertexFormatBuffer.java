package com.ferra13671.cometrenderer.vertex.format;

import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import lombok.Generated;
import lombok.NonNull;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL)
public final class VertexFormatBuffer {
   private final int glId;
   @NonNull
   private final VertexFormat vertexFormat;
   private GpuBuffer buffer = null;

   @Generated
   public int getGlId() {
      return this.glId;
   }

   @NonNull
   @Generated
   public VertexFormat getVertexFormat() {
      return this.vertexFormat;
   }

   @Generated
   public GpuBuffer getBuffer() {
      return this.buffer;
   }

   @Generated
   public VertexFormatBuffer(int glId, @NonNull VertexFormat vertexFormat) {
      if (vertexFormat == null) {
         throw new NullPointerException("vertexFormat is marked non-null but is null");
      }

      this.glId = glId;
      this.vertexFormat = vertexFormat;
   }

   @Generated
   public void setBuffer(GpuBuffer buffer) {
      this.buffer = buffer;
   }
}
