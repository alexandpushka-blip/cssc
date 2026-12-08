package tech.templar.util.net;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class Loading {
   public final ServerData server;
   public DynamicTexture texture;
   public Identifier id;

   public Loading(String address) {
      this.server = new ServerData(address, address, net.minecraft.client.multiplayer.ServerData.Type.OTHER);
   }

   public void release() {
      if (this.id != null) {
         Minecraft.getInstance().getTextureManager().release(this.id);
      } else if (this.texture != null) {
         this.texture.close();
      }

      this.texture = null;
      this.id = null;
   }
}
