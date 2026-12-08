package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset.ResourceTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.cosmetics.CosmeticCatalog;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerCosmeticsMixin {
   @Unique
   private PlayerSkin templar$originalSkin;
   @Unique
   private PlayerSkin templar$cosmeticSkin;
   @Unique
   private Identifier templar$cosmeticCape;

   @ModifyReturnValue(method = "getSkin", at = @At("RETURN"))
   private PlayerSkin templar$localCapeAndElytra(PlayerSkin original) {
      if (this != (Object)Minecraft.getInstance().player) {
         return original;
      }

      Identifier cosmeticCape = CosmeticCatalog.selectedCapeTexture();
      if (cosmeticCape == null) {
         return original;
      }

      if (this.templar$originalSkin != original || !java.util.Objects.equals(this.templar$cosmeticCape, cosmeticCape)) {
         this.templar$originalSkin = original;
         this.templar$cosmeticCape = cosmeticCape;
         ResourceTexture cape = new ResourceTexture(cosmeticCape.withPath(value -> value.substring("textures/".length(), value.length() - ".png".length())));
         this.templar$cosmeticSkin = new PlayerSkin(original.body(), cape, original.elytra(), original.model(), original.secure());
      }

      return this.templar$cosmeticSkin;
   }
}
