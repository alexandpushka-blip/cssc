package com.ferra13671.cometrenderer.vertex;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.buffer.BufferUsage;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.exceptions.impl.vertex.IndexOverflowException;
import com.ferra13671.cometrenderer.utils.IndexList;
import com.ferra13671.cometrenderer.utils.IndexType;
import com.ferra13671.cometrenderer.utils.MathUtils;
import com.ferra13671.cometrenderer.utils.Triangulator;
import java.nio.ByteBuffer;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;
import org.lwjgl.system.MemoryUtil;

@API(status = Status.MAINTAINED, since = "1.4")
public final class IndexBufferGenerator {
   private final int vertexCountInShape;
   private final int vertexCountInTriangulated;
   private final Triangulator triangulator;
   private GpuBuffer indexBuffer;
   private IndexType indexType = IndexType.SHORT;
   private int size;

   public IndexBufferGenerator(int vertexCountInShape, int vertexCountInTriangulated, Triangulator triangulator) {
      this.vertexCountInShape = vertexCountInShape;
      this.vertexCountInTriangulated = vertexCountInTriangulated;
      this.triangulator = triangulator;
   }

   public int getIndexCount(int vertices) {
      return vertices / this.vertexCountInShape * this.vertexCountInTriangulated;
   }

   public GpuBuffer getIndexBuffer(int requiredSize) {
      if (requiredSize > this.size) {
         if (this.indexBuffer != null) {
            this.indexBuffer.close();
         }

         this.indexBuffer = this.generateIndexBuffer(requiredSize);
         this.size = requiredSize;
      }

      return this.indexBuffer;
   }

   private GpuBuffer generateIndexBuffer(int requiredSize) {
      requiredSize = MathUtils.roundUpToMultiple(requiredSize, this.vertexCountInTriangulated);
      if (requiredSize > CometRenderer.getConfig().MAX_INDICES.getValue()) {
         CometRenderer.getExceptionManager().manageException(new IndexOverflowException());
      }

      this.indexType = IndexType.best(requiredSize);
      final ByteBuffer buffer = MemoryUtil.memAlloc(requiredSize * this.indexType.bytes);
      int shapeCount = requiredSize / this.vertexCountInTriangulated;

      try {
         for (int i = 0; i < shapeCount; i++) {
            this.triangulator.accept(new IndexList() {
               @Override
               public void index(int index) {
                  IndexBufferGenerator.this.indexType.putConsumer.accept(buffer, index);
               }

               @Override
               public void indexes(int... indexes) {
                  for (int index : indexes) {
                     this.index(index);
                  }
               }
            }, i * this.vertexCountInShape);
         }

         buffer.flip();
         return new GpuBuffer(buffer, BufferUsage.STATIC_DRAW, BufferTarget.ELEMENT_ARRAY_BUFFER, true);
      } finally {
         MemoryUtil.memFree(buffer);
      }
   }

   @Generated
   public int getVertexCountInShape() {
      return this.vertexCountInShape;
   }

   @Generated
   public int getVertexCountInTriangulated() {
      return this.vertexCountInTriangulated;
   }

   @Generated
   public IndexType getIndexType() {
      return this.indexType;
   }
}
