package tech.templar.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;

public final class TextureTargetCache implements AutoCloseable {
   public GpuTexture texture;
   public GpuTextureView view;
   public int width;
   public int height;

   public void ensure(String label, int w, int h, boolean attachment) {
      w = Math.max(1, w);
      h = Math.max(1, h);
      if (this.texture == null || this.texture.isClosed() || this.width != w || this.height != h) {
         this.close();
         int usage = 4 | (attachment ? 8 : 1);
         this.texture = RenderSystem.getDevice().createTexture(() -> label, usage, GpuFormat.RGBA8_UNORM, w, h, 1, 1);
         this.view = RenderSystem.getDevice().createTextureView(this.texture);
         this.width = w;
         this.height = h;
      }
   }

   @Override
   public void close() {
      if (this.view != null) {
         this.view.close();
         this.view = null;
      }

      if (this.texture != null) {
         this.texture.close();
         this.texture = null;
      }

      this.width = this.height = 0;
   }
}
