package tech.templar.base.mixins;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.render.ItemModelOverride;

@Mixin(ItemModelResolver.class)
public abstract class PlayerHeadItemModelResolverMixin {
   @Inject(method = "appendItemLayers", at = @At("HEAD"), cancellable = true)
   private void templar$forceVanillaPlayerHead(
      ItemStackRenderState state, ItemStack stack, ItemDisplayContext displayContext, Level level, ItemOwner itemOwner, int seed, CallbackInfo ci
   ) {
      if (ItemModelOverride.shouldOverride(stack)) {
         ItemModel model = ItemModelOverride.get();
         if (model != null) {
            ClientLevel clientLevel = level instanceof ClientLevel ? (ClientLevel)level : null;
            model.update(state, stack, (ItemModelResolver)(Object)this, displayContext, clientLevel, itemOwner, seed);
            ci.cancel();
         }
      }
   }
}
