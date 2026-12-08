package tech.templar.render;
import tech.templar.render.core.Mesh;
import tech.templar.render.core.VertexFormat;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import org.joml.Matrix4f;

public class BlurredRoundedRectDraw extends DrawCall {
   public final BlurProvider blurProvider;

   public BlurredRoundedRectDraw(BlurProvider blurProvider, Runnable preDrawRunnable) {
      this(blurProvider);
      this.preDrawRunnable = preDrawRunnable;
   }

   public BlurredRoundedRectDraw(BlurProvider blurProvider) {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, com.ferra13671.cometrenderer.vertex.format.VertexFormat.POSITION));
      this.blurProvider = blurProvider;
   }

   public BlurredRoundedRectDraw(BlurProvider blurProvider, int allocatorSize, Runnable preDrawRunnable) {
      this(blurProvider, allocatorSize);
      this.preDrawRunnable = preDrawRunnable;
   }

   public BlurredRoundedRectDraw(BlurProvider blurProvider, int allocatorSize) {
      super(
         com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(allocatorSize, DrawMode.QUADS, com.ferra13671.cometrenderer.vertex.format.VertexFormat.POSITION)
      );
      this.blurProvider = blurProvider;
   }

   public BlurredRoundedRectDraw rectSized(float x, float y, float width, float height) {
      return this.rectPositioned(x, y, x + width, y + height);
   }

   public BlurredRoundedRectDraw rectSized(float x, float y, float width, float height, Matrix4f matrix4f) {
      return this.rectPositioned(x, y, x + width, y + height, matrix4f);
   }

   public BlurredRoundedRectDraw rectPositioned(float x1, float y1, float x2, float y2) {
      this.meshBuilder.vertex(x1, y1, 0.0F);
      this.meshBuilder.vertex(x1, y2, 0.0F);
      this.meshBuilder.vertex(x2, y2, 0.0F);
      this.meshBuilder.vertex(x2, y1, 0.0F);
      return this;
   }

   public BlurredRoundedRectDraw rectPositioned(float x1, float y1, float x2, float y2, Matrix4f matrix4f) {
      this.meshBuilder.vertex(matrix4f, x1, y1, 0.0F);
      this.meshBuilder.vertex(matrix4f, x1, y2, 0.0F);
      this.meshBuilder.vertex(matrix4f, x2, y2, 0.0F);
      this.meshBuilder.vertex(matrix4f, x2, y1, 0.0F);
      return this;
   }

   public BlurredRoundedRectDraw tryDraw() {
      this.assertBuilt();
      this.assertNotClosed();
      if (this.mesh != null) {
         this.blurProvider.ensurePrepared();
      }

      super.tryDraw();
      return this;
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().BLIT);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      CometRenderer.getCurrentProgram().getSampler(0).set(this.blurProvider.getFramebuffer().getColorTextureId());
      CometRenderer.draw(this.mesh, false);
   }
}
