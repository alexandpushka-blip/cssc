package tech.templar.render;
import tech.templar.render.core.Mesh;
import tech.templar.render.core.Texture;
import tech.templar.render.core.VertexFormat;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.SamplerUniform;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import com.ferra13671.gltextureutils.GlTex;
import com.ferra13671.gltextureutils.atlas.TextureBorder;
import java.util.function.BiConsumer;
import org.joml.Matrix4f;

public class TexturedDraw extends DrawCall {
   public Runnable uploadRunnable = null;

   public TexturedDraw(Runnable preDrawRunnable) {
      this();
      this.preDrawRunnable = preDrawRunnable;
   }

   public TexturedDraw() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, com.ferra13671.cometrenderer.vertex.format.VertexFormat.POSITION_TEXTURE));
   }

   public TexturedDraw(int allocatorSize, Runnable preDrawRunnable) {
      this(allocatorSize);
      this.preDrawRunnable = preDrawRunnable;
   }

   public TexturedDraw(int allocatorSize) {
      super(
         com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(
            allocatorSize, DrawMode.QUADS, com.ferra13671.cometrenderer.vertex.format.VertexFormat.POSITION_TEXTURE
         )
      );
   }

   public TexturedDraw setTexture(int textureId) {
      SamplerUniform uniform = RenderBootstrap.getPrograms().POSITION_TEXTURE.getSampler(0);
      this.uploadRunnable = () -> uniform.set(textureId);
      return this;
   }

   public TexturedDraw setTexture(GlTex texture) {
      SamplerUniform uniform = RenderBootstrap.getPrograms().POSITION_TEXTURE.getSampler(0);
      this.uploadRunnable = () -> uniform.set(texture);
      return this;
   }

   public <T> TexturedDraw setTexture(BiConsumer<SamplerUniform, T> uploadConsumer, T texture) {
      SamplerUniform uniform = RenderBootstrap.getPrograms().POSITION_TEXTURE.getSampler(0);
      this.uploadRunnable = () -> uniform.set(uploadConsumer, texture);
      return this;
   }

   public TexturedDraw rectSized(float x, float y, float width, float height, TextureBorder textureBorder) {
      return this.rectPositioned(x, y, x + width, y + height, textureBorder);
   }

   public TexturedDraw rectSized(float x, float y, float width, float height, TextureBorder textureBorder, Matrix4f matrix4f) {
      return this.rectPositioned(x, y, x + width, y + height, textureBorder, matrix4f);
   }

   public TexturedDraw rectPositioned(float x1, float y1, float x2, float y2, TextureBorder textureBorder) {
      this.meshBuilder.vertex(x1, y1, 0.0F).element("Texture", VertexElementType.FLOAT, textureBorder.u1(), textureBorder.v1());
      this.meshBuilder.vertex(x1, y2, 0.0F).element("Texture", VertexElementType.FLOAT, textureBorder.u1(), textureBorder.v2());
      this.meshBuilder.vertex(x2, y2, 0.0F).element("Texture", VertexElementType.FLOAT, textureBorder.u2(), textureBorder.v2());
      this.meshBuilder.vertex(x2, y1, 0.0F).element("Texture", VertexElementType.FLOAT, textureBorder.u2(), textureBorder.v1());
      return this;
   }

   public TexturedDraw rectPositioned(float x1, float y1, float x2, float y2, TextureBorder textureBorder, Matrix4f matrix4f) {
      this.meshBuilder.vertex(matrix4f, x1, y1, 0.0F).element("Texture", VertexElementType.FLOAT, textureBorder.u1(), textureBorder.v1());
      this.meshBuilder.vertex(matrix4f, x1, y2, 0.0F).element("Texture", VertexElementType.FLOAT, textureBorder.u1(), textureBorder.v2());
      this.meshBuilder.vertex(matrix4f, x2, y2, 0.0F).element("Texture", VertexElementType.FLOAT, textureBorder.u2(), textureBorder.v2());
      this.meshBuilder.vertex(matrix4f, x2, y1, 0.0F).element("Texture", VertexElementType.FLOAT, textureBorder.u2(), textureBorder.v1());
      return this;
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().POSITION_TEXTURE);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      if (this.uploadRunnable != null) {
         this.uploadRunnable.run();
      }

      CometRenderer.draw(this.mesh, false);
   }
}
