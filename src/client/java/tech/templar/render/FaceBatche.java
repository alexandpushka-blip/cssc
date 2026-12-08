package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
import tech.templar.base.setting.Size;
import tech.templar.render.core.Texture;
import tech.templar.ui.RenderColorVertexElement;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.SamplerUniform;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import com.ferra13671.cometrenderer.vertex.mesh.MeshBuilder;
import com.ferra13671.gltextureutils.GlTex;
import com.ferra13671.gltextureutils.atlas.TextureBorder;
import java.util.function.BiConsumer;
import org.joml.Matrix4f;

public class FaceBatche extends DrawCall {
   public Runnable uploadRunnable = null;

   public FaceBatche(Runnable preDrawRunnable) {
      this();
      this.preDrawRunnable = preDrawRunnable;
   }

   public FaceBatche() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.ROUNDED_TEXTURE));
   }

   public FaceBatche(int allocatorSize, Runnable preDrawRunnable) {
      this(allocatorSize);
      this.preDrawRunnable = preDrawRunnable;
   }

   public FaceBatche(int allocatorSize) {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(allocatorSize, DrawMode.QUADS, CrmVertexFormats.ROUNDED_TEXTURE));
   }

   public FaceBatche setTexture(int textureId) {
      SamplerUniform uniform = RenderBootstrap.getPrograms().ROUNDED_TEXTURE.getSampler(0);
      this.uploadRunnable = () -> uniform.set(textureId);
      return this;
   }

   public FaceBatche setTexture(GlTex texture) {
      SamplerUniform uniform = RenderBootstrap.getPrograms().ROUNDED_TEXTURE.getSampler(0);
      this.uploadRunnable = () -> uniform.set(texture);
      return this;
   }

   public <T> FaceBatche setTexture(BiConsumer<SamplerUniform, T> uploadConsumer, T texture) {
      SamplerUniform uniform = RenderBootstrap.getPrograms().ROUNDED_TEXTURE.getSampler(0);
      this.uploadRunnable = () -> uniform.set(uploadConsumer, texture);
      return this;
   }

   public FaceBatche rectSized(float x, float y, float width, float height, float radius, RectColors rectColors, TextureBorder textureBorder) {
      return this.rectPositioned(x, y, x + width, y + height, radius, rectColors, textureBorder, null);
   }

   public FaceBatche rectSizedColor(float x, float y, float width, float height, float radius, Color color, TextureBorder textureBorder) {
      return this.rectPositionedColor(x, y, x + width, y + height, radius, color, textureBorder, null);
   }

   public FaceBatche rectSizedColorUv(float x, float y, float width, float height, float radius, Color color, float u1, float v1, float u2, float v2) {
      return this.rectPositionedColorUv(x, y, x + width, y + height, radius, color, u1, v1, u2, v2, null);
   }

   public FaceBatche rectSizedColorUvClipped(float x, float y, float width, float height, float radius, Color color, float u1, float v1, float u2, float v2) {
      return this.rectPositionedColorUv(x, y, x + width, y + height, radius, color, u1, v1, u2, v2, null, 0.0F);
   }

   public FaceBatche rectSizedColorUv(
      float x, float y, float width, float height, float radius, Color color, float u1, float v1, float u2, float v2, Matrix4f matrix4f
   ) {
      return this.rectPositionedColorUv(x, y, x + width, y + height, radius, color, u1, v1, u2, v2, matrix4f);
   }

   public FaceBatche rectSized(float x, float y, float width, float height, float radius, RectColors rectColors, TextureBorder textureBorder, Matrix4f matrix4f) {
      return this.rectPositioned(x, y, x + width, y + height, radius, rectColors, textureBorder, matrix4f);
   }

   public FaceBatche rectPositioned(float x1, float y1, float x2, float y2, float radius, RectColors rectColors, TextureBorder textureBorder) {
      return this.rectPositioned(x1, y1, x2, y2, radius, rectColors, textureBorder, null);
   }

   public FaceBatche rectPositionedColor(float x1, float y1, float x2, float y2, float radius, Color color, TextureBorder textureBorder) {
      return this.rectPositionedColor(x1, y1, x2, y2, radius, color, textureBorder, null);
   }

   public FaceBatche rectPositioned(float x1, float y1, float x2, float y2, float radius, RectColors rectColors, TextureBorder textureBorder, Matrix4f matrix4f) {
      float halfWidth = (x2 - x1) / 2.0F;
      float halfHeight = (y2 - y1) / 2.0F;
      float centerX = x1 + halfWidth;
      float centerY = y1 + halfHeight;
      x1 -= 2.0F;
      x2 += 2.0F;
      y1 -= 2.0F;
      y2 += 2.0F;
      this.vertex(x1, y1, matrix4f)
         .element("Texture", VertexElementType.FLOAT, textureBorder.u1(), textureBorder.v1())
         .element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x1y1Color())
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      this.vertex(x1, y2, matrix4f)
         .element("Texture", VertexElementType.FLOAT, textureBorder.u1(), textureBorder.v2())
         .element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x1y2Color())
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      this.vertex(x2, y2, matrix4f)
         .element("Texture", VertexElementType.FLOAT, textureBorder.u2(), textureBorder.v2())
         .element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x2y2Color())
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      this.vertex(x2, y1, matrix4f)
         .element("Texture", VertexElementType.FLOAT, textureBorder.u2(), textureBorder.v1())
         .element("Color", RenderColorVertexElement.RENDER_COLOR, rectColors.x2y1Color())
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      return this;
   }

   public FaceBatche rectPositionedColor(float x1, float y1, float x2, float y2, float radius, Color color, TextureBorder textureBorder, Matrix4f matrix4f) {
      return this.rectPositionedColorUv(x1, y1, x2, y2, radius, color, textureBorder.u1(), textureBorder.v1(), textureBorder.u2(), textureBorder.v2(), matrix4f);
   }

   public FaceBatche rectPositionedColorUv(
      float x1, float y1, float x2, float y2, float radius, Color color, float u1, float v1, float u2, float v2, Matrix4f matrix4f
   ) {
      return this.rectPositionedColorUv(x1, y1, x2, y2, radius, color, u1, v1, u2, v2, matrix4f, 2.0F);
   }

   public FaceBatche rectPositionedColorUv(
      float x1, float y1, float x2, float y2, float radius, Color color, float u1, float v1, float u2, float v2, Matrix4f matrix4f, float padding
   ) {
      float halfWidth = (x2 - x1) / 2.0F;
      float halfHeight = (y2 - y1) / 2.0F;
      float centerX = x1 + halfWidth;
      float centerY = y1 + halfHeight;
      x1 -= padding;
      x2 += padding;
      y1 -= padding;
      y2 += padding;
      this.vertex(x1, y1, matrix4f)
         .element("Texture", VertexElementType.FLOAT, u1, v1)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      this.vertex(x1, y2, matrix4f)
         .element("Texture", VertexElementType.FLOAT, u1, v2)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      this.vertex(x2, y2, matrix4f)
         .element("Texture", VertexElementType.FLOAT, u2, v2)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius);
      this.vertex(x2, y1, matrix4f)
         .element("Texture", VertexElementType.FLOAT, u2, v1)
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
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().ROUNDED_TEXTURE);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      if (this.uploadRunnable != null) {
         this.uploadRunnable.run();
      }

      CometRenderer.draw(this.mesh, false);
   }
}
