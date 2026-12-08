package tech.templar.ui;
import tech.templar.render.core.Color;

import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import lombok.Generated;
import org.lwjgl.system.MemoryUtil;

public final class RenderColorVertexElement {
   public static VertexElementType<Color> RENDER_COLOR = VertexElementType.builder(Color.class)
      .name("RenderColor")
      .size(16)
      .offset(4)
      .glId(5126)
      .uploadConsumer((pointer, data) -> {
         for (int i = 0; i < data.length; i++) {
            float[] color = data[i].getColor();
            long ptr = pointer + 16L * i;
            MemoryUtil.memPutFloat(ptr, color[0]);
            MemoryUtil.memPutFloat(ptr + 4L, color[1]);
            MemoryUtil.memPutFloat(ptr + 8L, color[2]);
            MemoryUtil.memPutFloat(ptr + 12L, color[3]);
         }
      })
      .build();

   @Generated
   public RenderColorVertexElement() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
