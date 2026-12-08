package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.base.setting.Size;
import tech.templar.ui.RenderColorVertexElement;

import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import com.ferra13671.cometrenderer.vertex.mesh.MeshBuilder;

public abstract class EffectDraw extends DrawCall {
   public EffectDraw(MeshBuilder meshBuilder) {
      super(meshBuilder);
   }

   public void emit(float x1, float y1, float x2, float y2, float radius, float param, float expand, Color color) {
      float hw = (x2 - x1) / 2.0F;
      float hh = (y2 - y1) / 2.0F;
      float cx = x1 + hw;
      float cy = y1 + hh;
      x1 -= expand;
      x2 += expand;
      y1 -= expand;
      y2 += expand;
      this.vertexFx(x1, y1, cx, cy, hw, hh, radius, param, color);
      this.vertexFx(x1, y2, cx, cy, hw, hh, radius, param, color);
      this.vertexFx(x2, y2, cx, cy, hw, hh, radius, param, color);
      this.vertexFx(x2, y1, cx, cy, hw, hh, radius, param, color);
   }

   public void vertexFx(float x, float y, float cx, float cy, float hw, float hh, float radius, float param, Color color) {
      this.meshBuilder
         .vertex(x, y, 0.0F)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, cx, cy)
         .element("Half Size", VertexElementType.FLOAT, hw, hh)
         .element("Radius", VertexElementType.FLOAT, radius)
         .element("Param", VertexElementType.FLOAT, param);
   }
}
