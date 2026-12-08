package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.cosmetics.ItemSkinCatalog;

@Mixin(ItemModelResolver.class)
public abstract class SwordItemModelMixin {
   // Replace only the visual ID; vanilla still receives the original stack for foil, tints and context.
   // In 26.2 both first-person rendering and third-person hand extraction resolve it every frame.
   @ModifyExpressionValue(
      method = "appendItemLayers(Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/ItemOwner;I)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;",
         ordinal = 0
      ),
      require = 1,
      allow = 1
   )
   private Object templar$selectItemModel(Object original, @Local(argsOnly = true) ItemStack stack) {
      ItemSkinCatalog catalog = null;
      if (stack.is(Items.NETHERITE_SWORD)) {
         catalog = ItemSkinCatalog.SWORDS;
      } else if (stack.is(Items.MACE)) {
         catalog = ItemSkinCatalog.MACES;
      } else if (stack.is(Items.BOW)) {
         catalog = ItemSkinCatalog.BOWS;
      }

      if (catalog == null) {
         return original;
      }

      Identifier selected = catalog.selectedModel();
      return selected != null ? selected : original;
   }
}
