package tech.templar.render;

import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ItemModelOverride {
   public static volatile ItemModel model;

   public static ItemModel get() {
      return model;
   }

   public static void set(ItemModel model) {
      ItemModelOverride.model = model;
   }

   public static boolean shouldOverride(ItemStack stack) {
      return stack.is(Items.PLAYER_HEAD) && stack.get(DataComponents.PROFILE) != null;
   }
}
