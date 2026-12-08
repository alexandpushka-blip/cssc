package tech.templar.render;
import tech.templar.render.core.Mesh;
import tech.templar.render.core.Color;
import tech.templar.base.setting.Size;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Vec2GlUniform;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import com.mojang.blaze3d.pipeline.BlendFunction;
import org.joml.Vector2f;
import tech.templar.util.render.CrmRuntime;

public class BlurBatch extends DrawCall {
   public final BlurProvider blurProvider;
   public final Vector2f inverseScreenSize = new Vector2f();

   public BlurBatch(BlurProvider blurProvider, Runnable preDrawRunnable) {
      this(blurProvider);
      this.preDrawRunnable = preDrawRunnable;
   }

   public BlurBatch(BlurProvider blurProvider) {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.ROUNDED_BLUR));
      this.blurProvider = blurProvider;
   }

   public BlurBatch(BlurProvider blurProvider, int allocatorSize, Runnable preDrawRunnable) {
      this(blurProvider, allocatorSize);
      this.preDrawRunnable = preDrawRunnable;
   }

   public BlurBatch(BlurProvider blurProvider, int allocatorSize) {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(allocatorSize, DrawMode.QUADS, CrmVertexFormats.ROUNDED_BLUR));
      this.blurProvider = blurProvider;
   }

   public BlurBatch rectSized(float x, float y, float width, float height, float radius) {
      return this.rectPositioned(x, y, x + width, y + height, radius);
   }

   public BlurBatch rectPositioned(float x1, float y1, float x2, float y2, float radius) {
      float halfWidth = (x2 - x1) / 2.0F;
      float halfHeight = (y2 - y1) / 2.0F;
      float centerX = x1 + halfWidth;
      float centerY = y1 + halfHeight;
      float opacity = Math.clamp(Color.getGlobalAlpha(), 0.0F, 1.0F);
      x1 -= 2.0F;
      x2 += 2.0F;
      y1 -= 2.0F;
      y2 += 2.0F;
      this.meshBuilder
         .vertex(x1, y1, 0.0F)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius)
         .element("Opacity", VertexElementType.FLOAT, opacity);
      this.meshBuilder
         .vertex(x1, y2, 0.0F)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius)
         .element("Opacity", VertexElementType.FLOAT, opacity);
      this.meshBuilder
         .vertex(x2, y2, 0.0F)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius)
         .element("Opacity", VertexElementType.FLOAT, opacity);
      this.meshBuilder
         .vertex(x2, y1, 0.0F)
         .element("Rect Position", VertexElementType.FLOAT, centerX, centerY)
         .element("Half Size", VertexElementType.FLOAT, halfWidth, halfHeight)
         .element("Radius", VertexElementType.FLOAT, radius)
         .element("Opacity", VertexElementType.FLOAT, opacity);
      return this;
   }

   public BlurBatch tryDraw() {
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
      boolean blending = CrmRuntime.blend;
      BlendFunction blend = CrmRuntime.blendFunction;
      Integer sampler = CrmRuntime.boundSamplers.remove(0);
      try {
         // Composite the captured RGB with the panel's coverage, including over emissive layers.
         CrmRuntime.blending(true);
         CrmRuntime.blendFunction = BlendFunction.TRANSLUCENT;
         CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().ROUNDED_BLUR);
         CometRenderer.applyShaderColorUniform();
         RenderBootstrap.applyMatrixUniform();
         Framebuffer screen = RenderBootstrap.getMainFramebuffer();
         this.inverseScreenSize
            .set(this.blurProvider.isDownsampled() ? 1.0F / screen.getWidth() : 0.0F, this.blurProvider.isDownsampled() ? 1.0F / screen.getHeight() : 0.0F);
         ((Vec2GlUniform)CometRenderer.getCurrentProgram().getUniform("inverseScreenSize", UniformType.VEC2)).set(this.inverseScreenSize);
         CometRenderer.getCurrentProgram().getSampler(0).set(this.blurProvider.getColorTextureId());
         CometRenderer.draw(this.mesh, false);
      } finally {
         CrmRuntime.blending(blending);
         CrmRuntime.blendFunction = blend;
         if (sampler == null) {
            CrmRuntime.boundSamplers.remove(0);
         } else {
            CrmRuntime.boundSamplers.put(0, sampler);
         }
      }
   }
}
