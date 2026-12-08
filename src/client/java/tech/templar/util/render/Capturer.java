package tech.templar.util.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.VertexFormat;
import tech.templar.render.RenderBootstrap;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferImpl;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo;
import com.ferra13671.cometrenderer.vertex.DrawMode;

public class Capturer implements HasFramebuffer {
   public final FramebufferImpl capturedFramebuffer = new FramebufferImpl(
      FramebufferInfo.builder().name("Captured framebuffer").useDepth(false).clearColor(java.awt.Color.blue).width(1).height(1).build()
   );

   @Override
   public Framebuffer getFramebuffer() {
      return this.capturedFramebuffer;
   }

   public void capture(Framebuffer framebuffer) {
      FramebufferResizer.resizeToParent(this.capturedFramebuffer, framebuffer);
      this.capturedFramebuffer.bind(true);
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().BLIT);
      CometRenderer.getCurrentProgram().getSampler(0).set(framebuffer.getColorTextureId());
      int width = framebuffer.getWidth();
      int height = framebuffer.getHeight();
      CometRenderer.draw(
         CometRenderer.createMesh(
            DrawMode.QUADS,
            com.ferra13671.cometrenderer.vertex.format.VertexFormat.POSITION,
            mesh -> mesh.vertex(0.0F, 0.0F, 0.0F).vertex(0.0F, height, 0.0F).vertex(width, height, 0.0F).vertex(width, 0.0F, 0.0F)
         )
      );
   }
}
