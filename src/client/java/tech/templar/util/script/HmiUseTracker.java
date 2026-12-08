package tech.templar.util.script;
import tech.templar.util.ui.Context;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;

public class HmiUseTracker {
   public static final ArrayDeque<Context> data = new ArrayDeque<>();

   public static void addData(Context info, ItemStack item) {
      if (!item.isEmpty() && item.getUseAnimation() != ItemUseAnimation.BLOCK && item.getUseAnimation() != ItemUseAnimation.TRIDENT) {
         data.add(info);
      }
   }

   public static Context get() {
      return !data.isEmpty()
         ? data.removeFirst()
         : new Context(
            false,
            0.0F,
            Minecraft.getInstance().player,
            InteractionHand.MAIN_HAND,
            false,
            HmiInitializer.deltaTime,
            0.0F,
            0.0F,
            0.0F,
            false,
            false,
            false,
            false,
            false,
            false,
            Items.AIR.getDefaultInstance()
         );
   }

   public static void clear() {
      data.clear();
   }
}
