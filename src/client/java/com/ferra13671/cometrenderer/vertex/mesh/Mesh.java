package com.ferra13671.cometrenderer.vertex.mesh;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.BufferTarget;
import com.ferra13671.cometrenderer.buffer.BufferUsage;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.buffer.allocator.Allocator;
import com.ferra13671.cometrenderer.buffer.allocator.IAllocator;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;

public class Mesh implements IMesh {
   private final VertexFormat vertexFormat;
   private final int vertexCount;
   private final int indexCount;
   private DrawMode drawMode;
   private final GpuBuffer vertexBuffer;

   public Mesh(IAllocator allocator, VertexFormat vertexFormat, int vertexCount, DrawMode drawMode) {
      this.vertexFormat = vertexFormat;
      this.vertexCount = vertexCount;
      this.indexCount = drawMode.getIndexCount(vertexCount);
      this.drawMode = drawMode;
      this.vertexBuffer = new GpuBuffer(allocator.getBuffer(), BufferUsage.STATIC_DRAW, BufferTarget.ARRAY_BUFFER, true);
   }

   public void changeDrawMode(DrawMode drawMode) {
      this.drawMode = drawMode;
   }

   @Override
   public int getVertexCount() {
      return this.vertexCount;
   }

   @Override
   public int getIndexCount() {
      return this.indexCount;
   }

   @Override
   public GpuBuffer getVertexBuffer() {
      return this.vertexBuffer;
   }

   @Override
   public DrawMode getDrawMode() {
      return this.drawMode;
   }

   @Override
   public VertexFormat getVertexFormat() {
      return this.vertexFormat;
   }

   @Override
   public void close() {
      this.vertexBuffer.close();
   }

   public static MeshBuilder builder(DrawMode drawMode, VertexFormat vertexFormat) {
      return builder(CometRenderer.getConfig().DEFAULT_MESH_ALLOCATOR_SIZE.getValue(), drawMode, vertexFormat);
   }

   public static MeshBuilder builder(int size, DrawMode drawMode, VertexFormat vertexFormat) {
      return builder(new Allocator(size), drawMode, vertexFormat, true);
   }

   public static MeshBuilder builder(IAllocator allocator, DrawMode drawMode, VertexFormat vertexFormat, boolean closeAllocatorAfterBuild) {
      return new MeshBuilder(allocator, drawMode, vertexFormat, closeAllocatorAfterBuild);
   }
}
