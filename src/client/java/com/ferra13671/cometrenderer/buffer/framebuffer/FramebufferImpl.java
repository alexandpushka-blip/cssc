package com.ferra13671.cometrenderer.buffer.framebuffer;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.NativeHooks;
import com.ferra13671.cometrenderer.State;
import com.ferra13671.gltextureutils.ColorMode;
import com.ferra13671.gltextureutils.GLTexture;
import com.ferra13671.gltextureutils.TextureFiltering;
import com.ferra13671.gltextureutils.TextureWrapping;
import com.ferra13671.gltextureutils.builder.GLTextureBuilder;
import java.awt.Color;
import lombok.Generated;

public class FramebufferImpl implements Framebuffer {
   private final String name;
   private final boolean useDepth;
   private final boolean useStencil;
   private final Color clearColor;
   private final double clearDepth;
   private final int clearStencil;
   private final int id = CometRenderer.getDevice().getDirectStateManager().createFramebuffer();
   protected GLTexture colorTexture;
   protected GLTexture depthAndStencilTexture;

   public FramebufferImpl(FramebufferInfo framebufferInfo) {
      this.name = framebufferInfo.getName();
      this.useDepth = framebufferInfo.isUseDepth();
      this.useStencil = framebufferInfo.isUseStencil();
      this.clearColor = framebufferInfo.getClearColor();
      this.clearDepth = framebufferInfo.getClearDepth();
      this.clearStencil = framebufferInfo.getClearStencil();
      this.resize(framebufferInfo.getWidth(), framebufferInfo.getHeight());
   }

   @Override
   public void resize(int width, int height) {
      this.deleteTextures();
      this.setColorTexture(
         GLTextureBuilder.empty().name(this.name + "[Color]").info(width, height).filtering(TextureFiltering.DEFAULT).wrapping(TextureWrapping.DEFAULT).build()
      );
      if (this.isUseDepth()) {
         this.setDepthAndStencilTexture(
            GLTextureBuilder.empty()
               .name(this.name + "[Depth]")
               .info(width, height, this.isUseStencil() ? ColorMode.DEPTH_AND_STENCIL : ColorMode.DEPTH)
               .filtering(TextureFiltering.DEFAULT)
               .wrapping(TextureWrapping.DEFAULT)
               .build()
         );
      }
   }

   public void setColorTexture(GLTexture colorTexture) {
      this.deleteColor();
      this.colorTexture = colorTexture;
      CometRenderer.getDevice().getDirectStateManager().attachFramebufferTexture(this, 36064, colorTexture);
   }

   public void setDepthAndStencilTexture(GLTexture depthAndStencilTexture) {
      if (this.isUseDepth()) {
         this.deleteDepthAndStencil();
         this.depthAndStencilTexture = depthAndStencilTexture;
         CometRenderer.getDevice().getDirectStateManager().attachFramebufferTexture(this, 33306, depthAndStencilTexture);
      }
   }

   @Override
   public int getColorTextureId() {
      return this.colorTexture != null ? this.colorTexture.getTexId() : -1;
   }

   @Override
   public int getDepthAndStencilTextureId() {
      return this.depthAndStencilTexture != null ? this.depthAndStencilTexture.getTexId() : -1;
   }

   @Override
   public int getWidth() {
      return this.colorTexture.getWidth();
   }

   @Override
   public int getHeight() {
      return this.colorTexture.getHeight();
   }

   @Override
   public void bind(boolean setViewport) {
      com.ferra13671.cometrenderer.State.FRAMEBUFFER.bindFramebuffer(this.id, setViewport, this.getWidth(), this.getHeight());
   }

   @Override
   public void clearColor() {
      NativeHooks.clear(this.id, this.clearColor, this.clearDepth, true, false);
   }

   @Override
   public void clearDepth() {
      NativeHooks.clear(this.id, this.clearColor, this.clearDepth, false, true);
   }

   @Override
   public void clearStencil() {
      NativeHooks.clear(this.id, this.clearColor, this.clearDepth, false, false);
   }

   @Override
   public void clearAll() {
      NativeHooks.clear(this.id, this.clearColor, this.clearDepth, true, true);
   }

   private void deleteTextures() {
      this.deleteColor();
      this.deleteDepthAndStencil();
   }

   private void deleteColor() {
      if (this.colorTexture != null) {
         this.colorTexture.delete();
         this.colorTexture = null;
      }
   }

   private void deleteDepthAndStencil() {
      if (this.depthAndStencilTexture != null) {
         this.depthAndStencilTexture.delete();
         this.depthAndStencilTexture = null;
      }
   }

   @Override
   public void delete() {
      NativeHooks.closeFramebuffer(this.id);
      this.deleteTextures();
      NativeHooks.deleteFramebuffers(this.id);
   }

   @Generated
   public boolean isUseDepth() {
      return this.useDepth;
   }

   @Generated
   public boolean isUseStencil() {
      return this.useStencil;
   }

   @Generated
   @Override
   public int getId() {
      return this.id;
   }

   @Generated
   public GLTexture getColorTexture() {
      return this.colorTexture;
   }

   @Generated
   public GLTexture getDepthAndStencilTexture() {
      return this.depthAndStencilTexture;
   }
}
