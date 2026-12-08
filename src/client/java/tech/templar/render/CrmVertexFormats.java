package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.base.setting.Size;
import tech.templar.render.core.Texture;
import tech.templar.render.core.VertexFormat;
import tech.templar.auth.Flow;
import tech.templar.ui.RenderColorVertexElement;
import tech.templar.util.render.Ring;

import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import lombok.Generated;

public final class CrmVertexFormats {
   public static com.ferra13671.cometrenderer.vertex.format.VertexFormat POSITION_COLOR = com.ferra13671.cometrenderer.vertex.format.VertexFormat.builder()
      .element("Color", RenderColorVertexElement.RENDER_COLOR, 1)
      .build();
   public static com.ferra13671.cometrenderer.vertex.format.VertexFormat LIST_SHADOW = com.ferra13671.cometrenderer.vertex.format.VertexFormat.builder()
      .element("Local", VertexElementType.FLOAT, 2)
      .build();
   public static com.ferra13671.cometrenderer.vertex.format.VertexFormat POSITION_TEXTURE_COLOR = POSITION_COLOR.toBuilder()
      .element(1, "Texture", VertexElementType.FLOAT, 2)
      .build();
   public static com.ferra13671.cometrenderer.vertex.format.VertexFormat ROUNDED_RECT = POSITION_COLOR.toBuilder()
      .element("Rect Position", VertexElementType.FLOAT, 2)
      .element("Half Size", VertexElementType.FLOAT, 2)
      .element("Radius", VertexElementType.FLOAT, 1)
      .build();
   public static com.ferra13671.cometrenderer.vertex.format.VertexFormat ROUNDED_BLUR = com.ferra13671.cometrenderer.vertex.format.VertexFormat.builder()
      .element("Rect Position", VertexElementType.FLOAT, 2)
      .element("Half Size", VertexElementType.FLOAT, 2)
      .element("Radius", VertexElementType.FLOAT, 1)
      .element("Opacity", VertexElementType.FLOAT, 1)
      .build();
   public static com.ferra13671.cometrenderer.vertex.format.VertexFormat ROUNDED_TEXTURE = ROUNDED_RECT.toBuilder()
      .element(1, "Texture", VertexElementType.FLOAT, 2)
      .build();
   public static com.ferra13671.cometrenderer.vertex.format.VertexFormat ROUNDED_FX = ROUNDED_RECT.toBuilder()
      .element("Param", VertexElementType.FLOAT, 1)
      .build();
   public static com.ferra13671.cometrenderer.vertex.format.VertexFormat SHIMMER_RECT = ROUNDED_RECT.toBuilder()
      .element("Color2", RenderColorVertexElement.RENDER_COLOR, 1)
      .element("Flow", VertexElementType.FLOAT, 2)
      .build();
   public static com.ferra13671.cometrenderer.vertex.format.VertexFormat ARC_RING = com.ferra13671.cometrenderer.vertex.format.VertexFormat.builder()
      .element("Color", RenderColorVertexElement.RENDER_COLOR, 1)
      .element("Rect Position", VertexElementType.FLOAT, 2)
      .element("Ring", VertexElementType.FLOAT, 2)
      .element("Rot", VertexElementType.FLOAT, 2)
      .element("Cap", VertexElementType.FLOAT, 2)
      .build();

   @Generated
   public CrmVertexFormats() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
