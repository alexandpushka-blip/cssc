package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
import tech.templar.base.setting.Size;
import tech.templar.auth.Flow;
import tech.templar.ui.RenderColorVertexElement;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.FloatUniform;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.element.VertexElementType;

public class ShimmerBatch extends DrawCall {
   public ShimmerBatch(Runnable preDrawRunnable) {
      this();
      this.preDrawRunnable = preDrawRunnable;
   }

   public ShimmerBatch() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.SHIMMER_RECT));
   }

   public ShimmerBatch rectSized(float x, float y, float width, float height, float radius, Color colorA, Color colorB, float flowX, float flowY) {
      float hw = width / 2.0F;
      float hh = height / 2.0F;
      float cx = x + hw;
      float cy = y + hh;
      float x1 = x - 2.0F;
      float y1 = y - 2.0F;
      float x2 = x + width + 2.0F;
      float y2 = y + height + 2.0F;
      this.vertexShimmer(x1, y1, cx, cy, hw, hh, radius, colorA, colorB, flowX, flowY);
      this.vertexShimmer(x1, y2, cx, cy, hw, hh, radius, colorA, colorB, flowX, flowY);
      this.vertexShimmer(x2, y2, cx, cy, hw, hh, radius, colorA, colorB, flowX, flowY);
      this.vertexShimmer(x2, y1, cx, cy, hw, hh, radius, colorA, colorB, flowX, flowY);
      return this;
   }

   public void vertexShimmer(float x, float y, float cx, float cy, float hw, float hh, float radius, Color colorA, Color colorB, float flowX, float flowY) {
      this.meshBuilder
         .vertex(x, y, 0.0F)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, colorA)
         .element("Rect Position", VertexElementType.FLOAT, cx, cy)
         .element("Half Size", VertexElementType.FLOAT, hw, hh)
         .element("Radius", VertexElementType.FLOAT, radius)
         .element("Color2", RenderColorVertexElement.RENDER_COLOR, colorB)
         .element("Flow", VertexElementType.FLOAT, flowX, flowY);
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().SHIMMER_RECT);
      float time = (float)(System.currentTimeMillis() % 1000000L) / 1000.0F;
      ((FloatUniform)CometRenderer.getCurrentProgram().getUniform("Time", UniformType.FLOAT)).set(time);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      CometRenderer.draw(this.mesh, false);
   }
}
