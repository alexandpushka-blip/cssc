package tech.templar.render;
import tech.templar.util.render.CrmRuntime;

import net.minecraft.client.renderer.texture.AbstractTexture;

public final class TextureIdResolver {
   public static int id(AbstractTexture texture) {
      if (texture == null || texture.getTextureView() == null) {
         return -1;
      }

      return CrmRuntime.resources().borrowTexture(texture.getTextureView());
   }

   public static void filtering(int handle, int filter) {
      CrmRuntime.samplerFiltering(handle, filter);
   }
}
