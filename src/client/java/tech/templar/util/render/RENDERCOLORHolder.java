package tech.templar.util.render;
import tech.templar.render.core.Color;
import tech.templar.ui.RenderColorVertexElement;

import com.ferra13671.cometrenderer.vertex.element.VertexElementType;

public final class RENDERCOLORHolder {
   public static final VertexElementType<Color> RENDER_COLOR = RenderColorVertexElement.RENDER_COLOR;

   private RENDERCOLORHolder() {
   }
}
