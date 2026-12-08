package tech.templar.util.render;

import java.util.ArrayDeque;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;

public class HasPendingUtil {
   public static final ArrayDeque<ItemStack> renderedItems = new ArrayDeque<>();

   public static boolean hasPending() {
      return !renderedItems.isEmpty();
   }

   public static void setItem(ItemStack item) {
      if (!item.isEmpty() && item.getUseAnimation() != ItemUseAnimation.BLOCK && item.getUseAnimation() != ItemUseAnimation.TRIDENT) {
         renderedItems.add(item);
      }
   }

   public static ItemStack getRenderedItem() {
      return !renderedItems.isEmpty() ? renderedItems.removeFirst() : ItemStack.EMPTY;
   }

   public static void clear() {
      renderedItems.clear();
   }
}
