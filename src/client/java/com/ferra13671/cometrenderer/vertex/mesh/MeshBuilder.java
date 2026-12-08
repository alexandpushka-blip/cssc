package com.ferra13671.cometrenderer.vertex.mesh;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.allocator.IAllocator;
import com.ferra13671.cometrenderer.exceptions.impl.vertex.BadVertexStructureException;
import com.ferra13671.cometrenderer.exceptions.impl.vertex.IllegalMeshBuilderStateException;
import com.ferra13671.cometrenderer.exceptions.impl.vertex.VertexOverflowException;
import com.ferra13671.cometrenderer.utils.Builder;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.element.VertexElement;
import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import com.ferra13671.cometrenderer.vertex.format.VertexFormat;
import java.util.stream.Collectors;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;
import tech.templar.render.core.Color;

public class MeshBuilder extends Builder<Mesh> implements IMeshBuilder {
   private final IAllocator allocator;
   private final DrawMode drawMode;
   private final VertexFormat vertexFormat;
   private final int vertexSize;
   private final int[] elementOffsets;
   private final int requiredMask;
   private final boolean closeAllocatorAfterBuild;
   private long vertexPointer = -1L;
   private final Vector3f scratch = new Vector3f();
   private int vertexCount;
   private int currentMask;
   private boolean built = false;

   public MeshBuilder(IAllocator bufferAllocator, DrawMode drawMode, VertexFormat vertexFormat, boolean closeAllocatorAfterBuild) {
      super("mesh");
      this.allocator = bufferAllocator;
      this.drawMode = drawMode;
      this.vertexFormat = vertexFormat;
      this.vertexSize = vertexFormat.getVertexSize();
      this.elementOffsets = vertexFormat.getElementOffsets();
      this.requiredMask = vertexFormat.getElementsMask() & -2;
      this.closeAllocatorAfterBuild = closeAllocatorAfterBuild;
   }

   private void assertNotBuilt() {
      if (this.built) {
         CometRenderer.getExceptionManager()
            .manageException(
               new IllegalMeshBuilderStateException(
                  "MeshBuilder has been already built.",
                  new String[]{"You are trying to use MeshBuilder after it has been built."},
                  new String[]{"Check your build or usage MeshBuilder method and fix it."}
               )
            );
      }
   }

   public Mesh buildNullable() {
      this.assertNotBuilt();
      this.assertVertexStructure();
      Mesh mesh = this.buildInternal();
      if (this.closeAllocatorAfterBuild) {
         this.allocator.close();
      }

      this.built = true;
      this.vertexPointer = -1L;
      return mesh;
   }

   public Mesh build() {
      Mesh mesh = this.buildNullable();
      if (mesh == null) {
         CometRenderer.getExceptionManager()
            .manageException(
               new IllegalMeshBuilderStateException(
                  "MeshBuilder was empty.",
                  new String[]{
                     "You haven't built any vertices in MeshBuilder and called MeshBuilder build via the 'buildThrowable' method, which throw an exception about the MeshBuilder being empty."
                  },
                  new String[]{
                     "If your rendering method assumes an empty MeshBuilder, call the builder via the 'buildNullable' method. If not, check your MeshBuilder method and fix it."
                  }
               )
            );
         return null;
      } else {
         return mesh;
      }
   }

   private Mesh buildInternal() {
      return this.vertexCount == 0 ? null : (this.allocator.isEmpty() ? null : new Mesh(this.allocator, this.vertexFormat, this.vertexCount, this.drawMode));
   }

   private long beginVertex() {
      this.assertNotBuilt();
      this.assertVertexStructure();
      this.vertexCount++;
      if (this.vertexCount >= CometRenderer.getConfig().MAX_VERTICES.getValue()) {
         CometRenderer.getExceptionManager().manageException(new VertexOverflowException());
      }

      long l = this.allocator.allocate(this.vertexSize);
      this.vertexPointer = l;
      return l;
   }

   private void assertVertexStructure() {
      if (this.vertexCount != 0 && this.currentMask != 0) {
         String string = this.vertexFormat.getElementsFromMask(this.currentMask).map(this.vertexFormat::getElementName).collect(Collectors.joining(", "));
         CometRenderer.getExceptionManager().manageException(new BadVertexStructureException(string));
      }
   }

   private long beginElement(VertexElement element) {
      int i = this.currentMask;
      int j = i & ~element.getMask();
      if (j == i) {
         return -1L;
      } else {
         this.currentMask = j;
         long l = this.vertexPointer;
         if (l == -1L) {
            CometRenderer.getExceptionManager()
               .manageException(
                  new IllegalMeshBuilderStateException(
                     "Not currently building vertex.",
                     new String[]{"You are trying to add data to vertex that has already been built."},
                     new String[]{"Check your vertex building method and fix it."}
                  )
               );
            return -1L;
         } else {
            return l + this.elementOffsets[element.getId()];
         }
      }
   }

   public MeshBuilder vertex(float x, float y, float z) {
      long l = this.beginVertex() + this.elementOffsets[0];
      this.currentMask = this.requiredMask;
      MemoryUtil.memPutFloat(l, x);
      MemoryUtil.memPutFloat(l + 4L, y);
      MemoryUtil.memPutFloat(l + 8L, z);
      return this;
   }

   public MeshBuilder vertex(Matrix4f matrix4f, float x, float y, float z) {
      Vector3f vec = matrix4f.transformPosition(x, y, z, this.scratch);
      return this.vertex(vec.x, vec.y, vec.z);
   }

   public <T> MeshBuilder element(String name, VertexElementType<T> elementType, T... values) {
      long pointer = this.beginElement(this.vertexFormat.getElement(name));
      if (pointer != -1L) {
         elementType.uploadConsumer().accept(pointer, values);
      }

      return this;
   }

   public MeshBuilder elementFloat(String name, float value) {
      long pointer = this.beginElement(this.vertexFormat.getElement(name));
      if (pointer != -1L) {
         MemoryUtil.memPutFloat(pointer, value);
      }

      return this;
   }

   public MeshBuilder elementFloat2(String name, float value, float value2) {
      long pointer = this.beginElement(this.vertexFormat.getElement(name));
      if (pointer != -1L) {
         MemoryUtil.memPutFloat(pointer, value);
         MemoryUtil.memPutFloat(pointer + 4L, value2);
      }

      return this;
   }

   public MeshBuilder elementColor(String name, Color color) {
      long pointer = this.beginElement(this.vertexFormat.getElement(name));
      if (pointer != -1L) {
         float[] rgba = color.getColor();
         MemoryUtil.memPutFloat(pointer, rgba[0]);
         MemoryUtil.memPutFloat(pointer + 4L, rgba[1]);
         MemoryUtil.memPutFloat(pointer + 8L, rgba[2]);
         MemoryUtil.memPutFloat(pointer + 12L, rgba[3]);
      }

      return this;
   }

   public MeshBuilder texturedQuad(float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, Color var9) {
      return MeshExt.texturedQuad(this, var1, var2, var3, var4, var5, var6, var7, var8, var9);
   }

   public void discard() {
      if (!this.built) {
         this.built = true;
         if (this.closeAllocatorAfterBuild) {
            this.allocator.close();
         }
      }
   }
}
