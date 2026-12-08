package tech.templar.util.render;

import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import lombok.Generated;

public final class FramebufferResizer {
   public static void resizeToParent(Framebuffer framebuffer, Framebuffer parent) {
      int width = parent.getWidth();
      int height = parent.getHeight();
      if (framebuffer.getWidth() != width || framebuffer.getHeight() != height) {
         framebuffer.resize(width, height);
         framebuffer.clearAll();
      }
   }

   @Generated
   public FramebufferResizer() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
