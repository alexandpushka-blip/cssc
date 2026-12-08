package com.ferra13671.cometrenderer.vertex.element;

import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL, since = "1.4")
public class VertexElement {
   private final int id;
   private final int mask;
   private final int count;
   private final int typeCount;
   private final int size;
   private final VertexElementType<?> type;

   public VertexElement(int id, int count, VertexElementType<?> type) {
      type.verify();
      this.id = id;
      this.mask = 1 << this.id;
      this.count = count;
      this.typeCount = count * (type.size() / type.offset());
      this.size = this.typeCount * type.size();
      this.type = type;
   }

   @Generated
   public int getId() {
      return this.id;
   }

   @Generated
   public int getMask() {
      return this.mask;
   }

   @Generated
   public int getCount() {
      return this.count;
   }

   @Generated
   public int getTypeCount() {
      return this.typeCount;
   }

   @Generated
   public int getSize() {
      return this.size;
   }

   @Generated
   public VertexElementType<?> getType() {
      return this.type;
   }
}
