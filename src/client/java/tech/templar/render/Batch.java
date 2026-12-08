package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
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

public class Batch extends DrawCall {
   public Runnable uploadRunnable = null;

   public Batch(Runnable preDrawRunnable) {
      this();
      this.preDrawRunnable = preDrawRunnable;
   }

   public Batch() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.POSITION_TEXTURE_COLOR));
   }

   public Batch(int allocatorSize, Runnable preDrawRunnable) {
      this(allocatorSize);
      this.preDrawRunnable = preDrawRunnable;
   }

   public Batch(int allocatorSize) {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(allocatorSize, DrawMode.QUADS, CrmVertexFormats.POSITION_TEXTURE_COLOR));
   }

   public Batch setTexture(int textureId) {
      SamplerUniform uniform = RenderBootstrap.getPrograms().POSITION_TEXTURE_COLOR.getSampler(0);
      this.uploadRunnable = () -> uniform.set(textureId);
      return this;
   }

   public Batch setTexture(GlTex texture) {
      SamplerUniform uniform = RenderBootstrap.getPrograms().POSITION_TEXTURE_COLOR.getSampler(0);
      this.uploadRunnable = () -> uniform.set(texture);
      return this;
   }

   public <T> Batch setTexture(BiConsumer<SamplerUniform, T> uploadConsumer, T texture) {
      SamplerUniform uniform = RenderBootstrap.getPrograms().POSITION_TEXTURE_COLOR.getSampler(0);
      this.uploadRunnable = () -> uniform.set(uploadConsumer, texture);
      return this;
   }

   public Batch rectSized(float x, float y, float width, float height, RectColors rectColors, TextureBorder textureBorder) {
      return this.rectPositioned(x, y, x + width, y + height, rectColors, textureBorder, null);
   }

   public Batch rectSizedColor(float x, float y, float width, float height, Color color, TextureBorder textureBorder) {
      return this.rectPositionedColor(x, y, x + width, y + height, color, textureBorder, null);
   }

   public Batch rectSizedColor(float x, float y, float width, float height, Color color, TextureBorder textureBorder, Matrix4f matrix4f) {
      return this.rectPositionedColor(x, y, x + width, y + height, color, textureBorder, matrix4f);
   }

   public Batch rectSizedColorUv(float x, float y, float width, float height, Color color, float u1, float v1, float u2, float v2) {
      return this.rectPositionedColorUv(x, y, x + width, y + height, color, u1, v1, u2, v2, null);
   }

   public Batch rectSizedColorUv(float x, float y, float width, float height, Color color, float u1, float v1, float u2, float v2, Matrix4f matrix4f) {
      return this.rectPositionedColorUv(x, y, x + width, y + height, color, u1, v1, u2, v2, matrix4f);
   }

   public Batch rectSized(float x, float y, float width, float height, RectColors rectColors, TextureBorder textureBorder, Matrix4f matrix4f) {
      return this.rectPositioned(x, y, x + width, y + height, rectColors, textureBorder, matrix4f);
   }

   public Batch rectPositioned(float x1, float y1, float x2, float y2, RectColors rectColors, TextureBorder textureBorder) {
      return this.rectPositioned(x1, y1, x2, y2, rectColors, textureBorder, null);
   }

   public Batch rectPositioned(float x1, float y1, float x2, float y2, RectColors rectColors, TextureBorder textureBorder, Matrix4f matrix4f) {
      this.vertex(x1, y1, matrix4f)
         .elementFloat2("Texture", textureBorder.u1(), textureBorder.v1())
         .elementColor("Color", rectColors.x1y1Color());
      this.vertex(x1, y2, matrix4f)
         .elementFloat2("Texture", textureBorder.u1(), textureBorder.v2())
         .elementColor("Color", rectColors.x1y2Color());
      this.vertex(x2, y2, matrix4f)
         .elementFloat2("Texture", textureBorder.u2(), textureBorder.v2())
         .elementColor("Color", rectColors.x2y2Color());
      this.vertex(x2, y1, matrix4f)
         .elementFloat2("Texture", textureBorder.u2(), textureBorder.v1())
         .elementColor("Color", rectColors.x2y1Color());
      return this;
   }

   public Batch rectPositionedColor(float x1, float y1, float x2, float y2, Color color, TextureBorder textureBorder, Matrix4f matrix4f) {
      return this.rectPositionedColorUv(x1, y1, x2, y2, color, textureBorder.u1(), textureBorder.v1(), textureBorder.u2(), textureBorder.v2(), matrix4f);
   }

   public Batch rectPositionedColorUv(float x1, float y1, float x2, float y2, Color color, float u1, float v1, float u2, float v2, Matrix4f matrix4f) {
      if (matrix4f == null) {
         this.meshBuilder.texturedQuad(x1, y1, x2, y2, u1, v1, u2, v2, color);
         return this;
      } else {
         this.vertex(x1, y1, matrix4f).elementFloat2("Texture", u1, v1).elementColor("Color", color);
         this.vertex(x1, y2, matrix4f).elementFloat2("Texture", u1, v2).elementColor("Color", color);
         this.vertex(x2, y2, matrix4f).elementFloat2("Texture", u2, v2).elementColor("Color", color);
         this.vertex(x2, y1, matrix4f).elementFloat2("Texture", u2, v1).elementColor("Color", color);
         return this;
      }
   }

   public Batch quad(
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float x4,
      float y4,
      float z4,
      RectColors rectColors,
      TextureBorder textureBorder
   ) {
      this.meshBuilder
         .vertex(x1, y1, z1)
         .elementFloat2("Texture", textureBorder.u1(), textureBorder.v1())
         .elementColor("Color", rectColors.x1y1Color());
      this.meshBuilder
         .vertex(x2, y2, z2)
         .elementFloat2("Texture", textureBorder.u1(), textureBorder.v2())
         .elementColor("Color", rectColors.x1y2Color());
      this.meshBuilder
         .vertex(x3, y3, z3)
         .elementFloat2("Texture", textureBorder.u2(), textureBorder.v2())
         .elementColor("Color", rectColors.x2y2Color());
      this.meshBuilder
         .vertex(x4, y4, z4)
         .elementFloat2("Texture", textureBorder.u2(), textureBorder.v1())
         .elementColor("Color", rectColors.x2y1Color());
      return this;
   }

   public MeshBuilder vertex(float x, float y, Matrix4f matrix4f) {
      return matrix4f != null ? this.meshBuilder.vertex(matrix4f, x, y, 0.0F) : this.meshBuilder.vertex(x, y, 0.0F);
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().POSITION_TEXTURE_COLOR);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      if (this.uploadRunnable != null) {
         this.uploadRunnable.run();
      }

      CometRenderer.draw(this.mesh, false);
   }
}
