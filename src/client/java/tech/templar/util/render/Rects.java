package tech.templar.util.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
import tech.templar.base.setting.Size;
import tech.templar.render.CrmVertexFormats;
import tech.templar.render.DrawCall;
import tech.templar.render.RectColors;
import tech.templar.render.RenderBootstrap;
import tech.templar.ui.RenderColorVertexElement;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import com.ferra13671.cometrenderer.vertex.mesh.MeshBuilder;
import org.joml.Matrix4f;
import org.joml.Vector4d;

public class Rects extends DrawCall {
   public Rects(Runnable preDrawRunnable) {
      this();
      this.preDrawRunnable = preDrawRunnable;
   }

   public Rects() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.ROUNDED_RECT));
   }

   public Rects(int allocatorSize, Runnable preDrawRunnable) {
      this(allocatorSize);
      this.preDrawRunnable = preDrawRunnable;
   }

   public Rects(int allocatorSize) {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(allocatorSize, DrawMode.QUADS, CrmVertexFormats.ROUNDED_RECT));
   }

   public Rects(MeshBuilder meshBuilder) {
      super(meshBuilder);
   }

   public Rects rectSized(float x, float y, float width, float height, float radius, RectColors rectColors) {
      return this.rectPositioned(x, y, x + width, y + height, radius, rectColors, null);
   }

   public Rects rectSizedColor(float x, float y, float width, float height, float radius, Color color) {
      return this.rectPositionedColor(x, y, x + width, y + height, radius, color, null);
   }

   /** Two non-overlapping halves keep top radii constant without a second alpha layer. */
   public Rects rectSizedTopRoundedColor(float x, float y, float width, float height, float radius, Color color) {
      float cx = x + width * 0.5F;
      float cy = y + height * 0.5F;
      float hw = width * 0.5F;
      float hh = height * 0.5F;
      float rounded = Math.clamp(radius, 0.0F, Math.min(hw, hh));
      this.clippedRect(x - 2.0F, y - 2.0F, x + width + 2.0F, cy, cx, cy, hw, hh, rounded, color);
      this.clippedRect(x - 2.0F, cy, x + width + 2.0F, y + height + 2.0F, cx, cy, hw, hh, 0.0F, color);
       return this;
   }

   /** Two flat quads share a 25-degree seam and the same rounded-rectangle mask. */
   public Rects rectSizedDiagonalSplitColor(float x, float y, float width, float height, float radius, Color left, Color right) {
      float cx = x + width * 0.5F;
      float cy = y + height * 0.5F;
      float hw = width * 0.5F;
      float hh = height * 0.5F;
      float rounded = Math.clamp(radius, 0.0F, Math.min(hw, hh));
      float top = y - 2.0F;
      float bottom = y + height + 2.0F;
      float topSplit = cx + (top - cy) * 0.46630766F;
      float bottomSplit = cx + (bottom - cy) * 0.46630766F;

      this.roundedVertex(x - 2.0F, top, cx, cy, hw, hh, rounded, left);
      this.roundedVertex(x - 2.0F, bottom, cx, cy, hw, hh, rounded, left);
      this.roundedVertex(bottomSplit, bottom, cx, cy, hw, hh, rounded, left);
      this.roundedVertex(topSplit, top, cx, cy, hw, hh, rounded, left);
      this.roundedVertex(topSplit, top, cx, cy, hw, hh, rounded, right);
      this.roundedVertex(bottomSplit, bottom, cx, cy, hw, hh, rounded, right);
      this.roundedVertex(x + width + 2.0F, bottom, cx, cy, hw, hh, rounded, right);
      this.roundedVertex(x + width + 2.0F, top, cx, cy, hw, hh, rounded, right);
      return this;
   }

   private void clippedRect(float x1, float y1, float x2, float y2, float cx, float cy,
                            float hw, float hh, float radius, Color color) {
      this.roundedVertex(x1, y1, cx, cy, hw, hh, radius, color);
      this.roundedVertex(x1, y2, cx, cy, hw, hh, radius, color);
      this.roundedVertex(x2, y2, cx, cy, hw, hh, radius, color);
      this.roundedVertex(x2, y1, cx, cy, hw, hh, radius, color);
   }

   private void roundedVertex(float x, float y, float cx, float cy, float hw, float hh, float radius, Color color) {
      this.vertex(x, y, null)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, cx, cy)
         .element("Half Size", VertexElementType.FLOAT, hw, hh)
         .element("Radius", VertexElementType.FLOAT, radius);
   }

   public Rects rectSizedColor(float x, float y, float width, float height, Vector4d corners, Color color) {
      return this.rectPositionedColor(x, y, x + width, y + height, corners, color, null);
   }

   public Rects rectSized(float x, float y, float width, float height, Vector4d corners, RectColors rectColors) {
      return this.rectPositioned(x, y, x + width, y + height, corners, rectColors, null);
   }

   public Rects rectSized(float x, float y, float width, float height, float radius, RectColors rectColors, Matrix4f matrix4f) {
      return this.rectPositioned(x, y, x + width, y + height, radius, rectColors, matrix4f);
   }

   public Rects rectSizedColor(float x, float y, float width, float height, float radius, Color color, Matrix4f matrix4f) {
      return this.rectPositionedColor(x, y, x + width, y + height, radius, color, matrix4f);
   }

   public Rects rectSized(float x, float y, float width, float height, Vector4d corners, RectColors rectColors, Matrix4f matrix4f) {
      return this.rectPositioned(x, y, x + width, y + height, corners, rectColors, matrix4f);
   }

   public Rects rectSizedColor(float x, float y, float width, float height, Vector4d corners, Color color, Matrix4f matrix4f) {
      return this.rectPositionedColor(x, y, x + width, y + height, corners, color, matrix4f);
   }

   public Rects rectPositioned(float x1, float y1, float x2, float y2, float radius, RectColors rectColors) {
      return this.rectPositioned(x1, y1, x2, y2, radius, rectColors, null);
   }

   public Rects rectPositionedColor(float x1, float y1, float x2, float y2, float radius, Color color) {
      return this.rectPositionedColor(x1, y1, x2, y2, radius, color, null);
   }

   public Rects rectPositionedColor(float x1, float y1, float x2, float y2, Vector4d corners, Color color) {
      return this.rectPositionedColor(x1, y1, x2, y2, corners, color, null);
   }

   public Rects rectPositionedColor(float x1, float y1, float x2, float y2, Vector4d corners, Color color, Matrix4f matrix4f) {
      float halfWidth = (x2 - x1) / 2.0F;
      float halfHeight = (y2 - y1) / 2.0F;
      float centerX = x1 + halfWidth;
      float centerY = y1 + halfHeight;
      x1 -= 2.0F;
      x2 += 2.0F;
      y1 -= 2.0F;
      y2 += 2.0F;
      this.vertex(x1, y1, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, (float)corners.x);
      this.vertex(x1, y2, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, (float)corners.y);
      this.vertex(x2, y2, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, (float)corners.z);
      this.vertex(x2, y1, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, (float)corners.w);
      return this;
   }

   public Rects rectPositioned(float x1, float y1, float x2, float y2, Vector4d corners, RectColors rectColors, Matrix4f matrix4f) {
      float halfWidth = (x2 - x1) / 2.0F;
      float halfHeight = (y2 - y1) / 2.0F;
      float centerX = x1 + halfWidth;
      float centerY = y1 + halfHeight;
      x1 -= 2.0F;
      x2 += 2.0F;
      y1 -= 2.0F;
      y2 += 2.0F;
      this.vertex(x1, y1, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x1y1Color())
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, (float)corners.x);
      this.vertex(x1, y2, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x1y2Color())
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, (float)corners.y);
      this.vertex(x2, y2, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x2y2Color())
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, (float)corners.z);
      this.vertex(x2, y1, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x2y1Color())
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, (float)corners.w);
      return this;
   }

   public Rects rectPositioned(float x1, float y1, float x2, float y2, float radius, RectColors rectColors, Matrix4f matrix4f) {
      float halfWidth = (x2 - x1) / 2.0F;
      float halfHeight = (y2 - y1) / 2.0F;
      float centerX = x1 + halfWidth;
      float centerY = y1 + halfHeight;
      x1 -= 2.0F;
      x2 += 2.0F;
      y1 -= 2.0F;
      y2 += 2.0F;
      this.vertex(x1, y1, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x1y1Color())
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      this.vertex(x1, y2, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x1y2Color())
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      this.vertex(x2, y2, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x2y2Color())
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      this.vertex(x2, y1, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x2y1Color())
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      return this;
   }

   public Rects rectPositionedColor(float x1, float y1, float x2, float y2, float radius, Color color, Matrix4f matrix4f) {
      float halfWidth = (x2 - x1) / 2.0F;
      float halfHeight = (y2 - y1) / 2.0F;
      float centerX = x1 + halfWidth;
      float centerY = y1 + halfHeight;
      x1 -= 2.0F;
      x2 += 2.0F;
      y1 -= 2.0F;
      y2 += 2.0F;
      this.vertex(x1, y1, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      this.vertex(x1, y2, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      this.vertex(x2, y2, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      this.vertex(x2, y1, matrix4f)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      return this;
   }

   public MeshBuilder vertex(float x, float y, Matrix4f matrix4f) {
      return matrix4f != null ? this.meshBuilder.vertex(matrix4f, x, y, 0.0F) : this.meshBuilder.vertex(x, y, 0.0F);
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().ROUNDED_RECT);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      CometRenderer.draw(this.mesh, false);
   }
}
