package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.FloatUniform;
import com.ferra13671.cometrenderer.vertex.DrawMode;

public class SpinBatch extends EffectDraw {
   public SpinBatch(Runnable preDrawRunnable) {
      this();
      this.preDrawRunnable = preDrawRunnable;
   }

   public SpinBatch() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.ROUNDED_FX));
   }

   public SpinBatch rectSized(float x, float y, float width, float height, float radius, float thickness, Color color) {
      this.emit(x, y, x + width, y + height, radius, thickness, 2.0F, color);
      return this;
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().SPIN_STROKE);
      float time = (float)(System.currentTimeMillis() % 1000000L) / 1000.0F;
      ((FloatUniform)CometRenderer.getCurrentProgram().getUniform("Time", UniformType.FLOAT)).set(time);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      CometRenderer.draw(this.mesh, false);
   }
}
