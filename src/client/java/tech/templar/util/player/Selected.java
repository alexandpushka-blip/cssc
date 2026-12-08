package tech.templar.util.player;
import tech.templar.render.core.Texture;

import net.minecraft.core.ClientAsset.ResourceTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public enum Selected {
   WHITE("white", "entity/equipment/capes/white");

   public final String id;
   public final net.minecraft.core.ClientAsset.Texture texture;

   Selected(String id, String path) {
      this.id = id;
      this.texture = new ResourceTexture(Identifier.fromNamespaceAndPath("templar", path));
   }

   public Component label() {
      return Component.translatable("templar.cosmetics.cape." + this.id);
   }

   public net.minecraft.core.ClientAsset.Texture texture() {
      return this.texture;
   }
}
