package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.vertex.DrawMode;

public class Outlines extends EffectDraw {
   public Outlines(Runnable preDrawRunnable) {
      this();
      this.preDrawRunnable = preDrawRunnable;
   }

   public Outlines() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.ROUNDED_FX));
   }

   public Outlines rectSized(float x, float y, float width, float height, float radius, float thickness, Color color) {
      this.emit(x, y, x + width, y + height, radius, thickness, 2.0F, color);
      return this;
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().RECT_OUTLINE);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      CometRenderer.draw(this.mesh, false);
   }
}
