package tech.templar.util.render;
import tech.templar.render.core.Color;

import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Vector4f;

public class FramebufferProxy implements Framebuffer {
   public final RenderTarget framebuffer;
   public final java.awt.Color clearColor;
   public final double clearDepth;

   public FramebufferProxy(RenderTarget framebuffer, java.awt.Color clearColor, double clearDepth, int clearStencil) {
      this.framebuffer = framebuffer;
      this.clearColor = clearColor;
      this.clearDepth = clearDepth;
   }

   public void resize(int width, int height) {
      this.framebuffer.resize(width, height);
   }

   public int getWidth() {
      return this.framebuffer.width;
   }

   public int getHeight() {
      return this.framebuffer.height;
   }

   public int getId() {
      return CrmRuntime.target(this.framebuffer);
   }

   public void bind(boolean setViewport) {
      com.ferra13671.cometrenderer.State.FRAMEBUFFER.bindFramebuffer(this.getId(), setViewport, this.getWidth(), this.getHeight());
   }

   public int getColorTextureId() {
      return CrmRuntime.resources().borrowTexture(this.framebuffer.getColorTextureView());
   }

   public int getDepthAndStencilTextureId() {
      return this.framebuffer.useDepth ? CrmRuntime.resources().borrowTexture(this.framebuffer.getDepthTextureView()) : -1;
   }

   public void clearColor() {
      RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.framebuffer.getColorTexture(), this.clearColorVector());
   }

   public void clearDepth() {
      if (this.framebuffer.useDepth) {
         RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(this.framebuffer.getDepthTexture(), this.clearDepth);
      }
   }

   public void clearStencil() {
   }

   public void clearAll() {
      if (this.framebuffer.useDepth) {
         RenderSystem.getDevice()
            .createCommandEncoder()
            .clearColorAndDepthTextures(this.framebuffer.getColorTexture(), this.clearColorVector(), this.framebuffer.getDepthTexture(), this.clearDepth);
      } else {
         this.clearColor();
      }
   }

   public Vector4f clearColorVector() {
      return new Vector4f(
         this.clearColor.getRed() / 255.0F, this.clearColor.getGreen() / 255.0F, this.clearColor.getBlue() / 255.0F, this.clearColor.getAlpha() / 255.0F
      );
   }

   public void delete() {
      this.framebuffer.destroyBuffers();
   }
}
