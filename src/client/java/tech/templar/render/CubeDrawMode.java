package tech.templar.render;

import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.IndexBufferGenerator;
import lombok.Generated;

public final class CubeDrawMode {
   public static final DrawMode CUBE = new DrawMode(
      4,
      new IndexBufferGenerator(
         8,
         36,
         (indexList, firstVertexIndex) -> indexList.indexes(
            new int[]{
               firstVertexIndex,
               firstVertexIndex + 1,
               firstVertexIndex + 2,
               firstVertexIndex + 2,
               firstVertexIndex + 3,
               firstVertexIndex,
               firstVertexIndex + 4,
               firstVertexIndex + 5,
               firstVertexIndex + 6,
               firstVertexIndex + 6,
               firstVertexIndex + 7,
               firstVertexIndex + 4,
               firstVertexIndex,
               firstVertexIndex + 3,
               firstVertexIndex + 4,
               firstVertexIndex + 4,
               firstVertexIndex + 7,
               firstVertexIndex,
               firstVertexIndex + 2,
               firstVertexIndex + 1,
               firstVertexIndex + 6,
               firstVertexIndex + 6,
               firstVertexIndex + 5,
               firstVertexIndex + 2,
               firstVertexIndex + 3,
               firstVertexIndex + 2,
               firstVertexIndex + 5,
               firstVertexIndex + 5,
               firstVertexIndex + 4,
               firstVertexIndex + 3,
               firstVertexIndex + 1,
               firstVertexIndex,
               firstVertexIndex + 7,
               firstVertexIndex + 7,
               firstVertexIndex + 6,
               firstVertexIndex + 1
            }
         )
      )
   );
   public static final DrawMode CUBE_OUTLINE = new DrawMode(
      1,
      new IndexBufferGenerator(
         8,
         24,
         (indexList, firstVertexIndex) -> indexList.indexes(
            new int[]{
               firstVertexIndex,
               firstVertexIndex + 1,
               firstVertexIndex + 1,
               firstVertexIndex + 2,
               firstVertexIndex + 2,
               firstVertexIndex + 3,
               firstVertexIndex + 3,
               firstVertexIndex,
               firstVertexIndex + 7,
               firstVertexIndex + 6,
               firstVertexIndex + 6,
               firstVertexIndex + 5,
               firstVertexIndex + 5,
               firstVertexIndex + 4,
               firstVertexIndex + 4,
               firstVertexIndex + 7,
               firstVertexIndex,
               firstVertexIndex + 7,
               firstVertexIndex + 3,
               firstVertexIndex + 4,
               firstVertexIndex + 2,
               firstVertexIndex + 5,
               firstVertexIndex + 1,
               firstVertexIndex + 6
            }
         )
      )
   );

   @Generated
   public CubeDrawMode() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
