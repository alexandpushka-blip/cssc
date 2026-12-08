package tech.templar.render.particle;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
import tech.templar.render.CrmVertexFormats;
import tech.templar.render.EffectDraw;
import tech.templar.render.RenderBootstrap;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.vertex.DrawMode;

public class SparkBatch extends EffectDraw {
   public SparkBatch(Runnable preDrawRunnable) {
      this();
      this.preDrawRunnable = preDrawRunnable;
   }

   public SparkBatch() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.ROUNDED_FX));
   }

   public SparkBatch rectSized(float x, float y, float width, float height, float radius, float softness, Color color) {
      this.emit(x, y, x + width, y + height, radius, softness, softness + 2.0F, color);
      return this;
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().RECT_SHADOW);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      CometRenderer.draw(this.mesh, false);
   }
}
