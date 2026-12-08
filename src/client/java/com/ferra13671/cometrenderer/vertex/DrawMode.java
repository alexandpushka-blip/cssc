package com.ferra13671.cometrenderer.vertex;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.4")
public record DrawMode(int glId, IndexBufferGenerator indexBufferGenerator) {
   public static final DrawMode LINES = new DrawMode(1, null);
   public static final DrawMode LINE_STRIP = new DrawMode(3, null);
   public static final DrawMode TRIANGLES = new DrawMode(4, null);
   public static final DrawMode TRIANGLE_STRIP = new DrawMode(5, null);
   public static final DrawMode TRIANGLE_FAN = new DrawMode(6, null);
   public static final DrawMode QUADS = new DrawMode(
      4,
      new IndexBufferGenerator(
         4,
         6,
         (indexList, firstVertexIndex) -> indexList.indexes(
            firstVertexIndex, firstVertexIndex + 1, firstVertexIndex + 2, firstVertexIndex + 2, firstVertexIndex + 3, firstVertexIndex
         )
      )
   );

   @API(status = Status.MAINTAINED, since = "2.9.1")
   public int getIndexCount(int vertexCount) {
      return this.indexBufferGenerator == null ? vertexCount : this.indexBufferGenerator.getIndexCount(vertexCount);
   }
}
