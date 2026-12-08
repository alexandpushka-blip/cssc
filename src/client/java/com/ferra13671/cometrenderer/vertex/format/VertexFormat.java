package com.ferra13671.cometrenderer.vertex.format;
import tech.templar.render.core.Color;
import tech.templar.render.core.Texture;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.GpuBuffer;
import com.ferra13671.cometrenderer.exceptions.impl.vertex.NoSuchVertexElementException;
import com.ferra13671.cometrenderer.vertex.element.VertexElement;
import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import java.io.Closeable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.4")
public class VertexFormat implements Closeable {
   public static final VertexFormat POSITION = builder().build();
   public static final VertexFormat POSITION_COLOR = builder().element("Color", VertexElementType.FLOAT, 4).build();
   public static final VertexFormat POSITION_TEXTURE = builder().element("Texture", VertexElementType.FLOAT, 2).build();
   public static final VertexFormat POSITION_COLOR_TEXTURE = POSITION_COLOR.toBuilder().element("Texture", VertexElementType.FLOAT, 2).build();
   public static final VertexFormat POSITION_TEXTURE_COLOR = POSITION_TEXTURE.toBuilder().element("Color", VertexElementType.FLOAT, 4).build();
   @API(status = Status.INTERNAL)
   private final VertexElement[] vertexElements;
   private final String[] names;
   private final HashMap<String, VertexElement> elementsForNames = new HashMap<>();
   @API(status = Status.INTERNAL)
   private final int elementsMask;
   @API(status = Status.INTERNAL)
   private final int vertexSize;
   @API(status = Status.INTERNAL)
   private final int[] elementOffsets;
   private VertexFormatBuffer buffer = null;

   @API(status = Status.INTERNAL)
   public VertexFormat(List<VertexElement> vertexElements, List<String> elementNames) {
      this.vertexElements = vertexElements.toArray(new VertexElement[0]);
      this.names = elementNames.toArray(new String[0]);
      this.elementOffsets = new int[this.vertexElements.length];
      this.elementsMask = Arrays.stream(this.vertexElements).mapToInt(VertexElement::getMask).reduce(0, (a, b) -> a | b);
      int size = 0;
      int elementOffset = 0;

      for (int i = 0; i < this.vertexElements.length; i++) {
         VertexElement vertexElement = this.vertexElements[i];
         size += vertexElement.getSize();
         this.elementOffsets[i] = elementOffset;
         elementOffset += vertexElement.getSize();
         this.elementsForNames.put(this.names[i], vertexElement);
      }

      this.vertexSize = size;
   }

   @Override
   public void close() {
      GpuBuffer buffer = this.buffer.getBuffer();
      if (buffer != null) {
         buffer.close();
      }
   }

   @API(status = Status.INTERNAL)
   public Stream<VertexElement> getElementsFromMask(int mask) {
      return Arrays.stream(this.vertexElements).filter(element -> element != null && (mask & element.getMask()) != 0);
   }

   @API(status = Status.MAINTAINED)
   public VertexElement getElement(String name) {
      VertexElement vertexElement = this.elementsForNames.get(name);
      if (vertexElement == null) {
         CometRenderer.getExceptionManager().manageException(new NoSuchVertexElementException(name));
      }

      return vertexElement;
   }

   @API(status = Status.INTERNAL)
   public String getElementName(VertexElement vertexElement) {
      return this.names[vertexElement.getId()];
   }

   @API(status = Status.INTERNAL)
   public int getElementOffset(VertexElement vertexElement) {
      return this.elementOffsets[vertexElement.getId()];
   }

   @API(status = Status.INTERNAL)
   public VertexFormatBuffer getOrCreateBuffer(Supplier<VertexFormatBuffer> bufferSupplier) {
      if (this.buffer == null) {
         this.buffer = bufferSupplier.get();
      }

      return this.buffer;
   }

   @API(status = Status.EXPERIMENTAL, since = "2.7")
   public VertexFormatBuilder toBuilder() {
      VertexFormatBuilder builder = new VertexFormatBuilder();

      for (String name : this.names) {
         VertexElement element = this.elementsForNames.get(name);
         builder.element(name, element.getType(), element.getCount());
      }

      return builder;
   }

   public static VertexFormatBuilder builder() {
      return new VertexFormatBuilder().element("Position", VertexElementType.FLOAT, 3);
   }

   @Generated
   public VertexElement[] getVertexElements() {
      return this.vertexElements;
   }

   @Generated
   public int getElementsMask() {
      return this.elementsMask;
   }

   @Generated
   public int getVertexSize() {
      return this.vertexSize;
   }

   @Generated
   public int[] getElementOffsets() {
      return this.elementOffsets;
   }
}
