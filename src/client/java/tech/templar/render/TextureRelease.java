package tech.templar.render;

import com.mojang.blaze3d.textures.GpuTextureView;

public record TextureRelease(GpuTextureView view, boolean owned) {

   public void release() {
      if (this.owned) {
         try {
            this.view.close();
         } finally {
            this.view.texture().close();
         }
      }
   }
}
