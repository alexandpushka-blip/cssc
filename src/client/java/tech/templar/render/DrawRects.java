package tech.templar.render;
import tech.templar.render.core.Mesh;
import tech.templar.util.render.HasFramebuffer;
import tech.templar.util.render.Rects;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Vec2GlUniform;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import org.joml.Vector2f;

public class DrawRects extends Rects {
   public static final Vector2f TEXEL_FETCH = new Vector2f();
   public final HasFramebuffer hasFramebuffer;

   public DrawRects(HasFramebuffer hasFramebuffer, Runnable preDrawRunnable) {
      this(hasFramebuffer);
      this.preDrawRunnable = preDrawRunnable;
   }

   public DrawRects(HasFramebuffer hasFramebuffer) {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.ROUNDED_RECT));
      this.hasFramebuffer = hasFramebuffer;
   }

   public DrawRects(HasFramebuffer hasFramebuffer, int allocatorSize, Runnable preDrawRunnable) {
      this(hasFramebuffer, allocatorSize);
      this.preDrawRunnable = preDrawRunnable;
   }

   public DrawRects(HasFramebuffer hasFramebuffer, int allocatorSize) {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(allocatorSize, DrawMode.QUADS, CrmVertexFormats.ROUNDED_RECT));
      this.hasFramebuffer = hasFramebuffer;
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().LIQUID_GLASS);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      Framebuffer framebuffer = this.hasFramebuffer.getFramebuffer();
      CometRenderer.getCurrentProgram().getSampler(0).set(framebuffer.getColorTextureId());
      ((Vec2GlUniform)CometRenderer.getCurrentProgram().getUniform("texelFetch", UniformType.VEC2))
         .set(TEXEL_FETCH.set(1.0F / framebuffer.getWidth(), 1.0F / framebuffer.getHeight()));
      CometRenderer.draw(this.mesh, false);
   }
}
