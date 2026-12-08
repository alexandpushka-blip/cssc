package tech.templar.util.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
import tech.templar.render.CrmVertexFormats;
import tech.templar.render.DrawCall;
import tech.templar.render.RectColors;
import tech.templar.render.RenderBootstrap;
import tech.templar.ui.RenderColorVertexElement;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import org.joml.Matrix4f;

public class Strokes extends DrawCall {
   public Strokes(Runnable preDrawRunnable) {
      this();
      this.preDrawRunnable = preDrawRunnable;
   }

   public Strokes() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.POSITION_COLOR));
   }

   public Strokes(int allocatorSize, Runnable preDrawRunnable) {
      this(allocatorSize);
      this.preDrawRunnable = preDrawRunnable;
   }

   public Strokes(int allocatorSize) {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(allocatorSize, DrawMode.QUADS, CrmVertexFormats.POSITION_COLOR));
   }

   public Strokes rectSized(float x, float y, float width, float height, RectColors rectColors) {
      return this.rectPositioned(x, y, x + width, y + height, rectColors);
   }

   public Strokes rectSizedColor(float x, float y, float width, float height, Color color) {
      return this.rectPositionedColor(x, y, x + width, y + height, color);
   }

   public Strokes rectSized(float x, float y, float width, float height, RectColors rectColors, Matrix4f matrix4f) {
      return this.rectPositioned(x, y, x + width, y + height, rectColors, matrix4f);
   }

   public Strokes rectSizedColor(float x, float y, float width, float height, Color color, Matrix4f matrix4f) {
      return this.rectPositionedColor(x, y, x + width, y + height, color, matrix4f);
   }

   public Strokes rectPositioned(float x1, float y1, float x2, float y2, RectColors rectColors) {
      this.meshBuilder.vertex(x1, y1, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x1y1Color());
      this.meshBuilder.vertex(x1, y2, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x1y2Color());
      this.meshBuilder.vertex(x2, y2, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x2y2Color());
      this.meshBuilder.vertex(x2, y1, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x2y1Color());
      return this;
   }

   public Strokes rectPositionedColor(float x1, float y1, float x2, float y2, Color color) {
      this.meshBuilder.vertex(x1, y1, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, color);
      this.meshBuilder.vertex(x1, y2, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, color);
      this.meshBuilder.vertex(x2, y2, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, color);
      this.meshBuilder.vertex(x2, y1, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, color);
      return this;
   }

   public Strokes rectPositioned(float x1, float y1, float x2, float y2, RectColors rectColors, Matrix4f matrix4f) {
      this.meshBuilder.vertex(matrix4f, x1, y1, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x1y1Color());
      this.meshBuilder.vertex(matrix4f, x1, y2, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x1y2Color());
      this.meshBuilder.vertex(matrix4f, x2, y2, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x2y2Color());
      this.meshBuilder.vertex(matrix4f, x2, y1, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x2y1Color());
      return this;
   }

   public Strokes rectPositionedColor(float x1, float y1, float x2, float y2, Color color, Matrix4f matrix4f) {
      this.meshBuilder.vertex(matrix4f, x1, y1, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, color);
      this.meshBuilder.vertex(matrix4f, x1, y2, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, color);
      this.meshBuilder.vertex(matrix4f, x2, y2, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, color);
      this.meshBuilder.vertex(matrix4f, x2, y1, 0.0F).element("Color", RenderColorVertexElement.RENDER_COLOR, color);
      return this;
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().POSITION_COLOR);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      CometRenderer.draw(this.mesh, false);
   }
}
