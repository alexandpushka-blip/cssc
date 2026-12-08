package tech.templar.util.render;
import tech.templar.render.core.Color;

import net.minecraft.world.item.ItemStack;

public final class HasDurabilityUtil {
   public static final String[] PERCENT_LABELS = new String[101];

   public static boolean hasDurability(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.isDamageableItem() && stack.getMaxDamage() > 0;
   }

   public static float remaining(ItemStack stack) {
      return !hasDurability(stack) ? 1.0F : Math.clamp(1.0F - (float)stack.getDamageValue() / stack.getMaxDamage(), 0.0F, 1.0F);
   }

   public static String label(float remaining) {
      return PERCENT_LABELS[Math.clamp(Math.round(remaining * 100.0F), 0, 100)];
   }

   public static Color color(float remaining, float alpha) {
      return remaining <= 0.15F
         ? Color.of(255.0F, 99.0F, 115.0F, 255.0 * alpha)
         : (remaining <= 0.35F ? Color.of(255.0F, 199.0F, 91.0F, 255.0 * alpha) : Color.of(108.0F, 224.0F, 160.0F, 255.0 * alpha));
   }

   static {
      for (int i = 0; i <= 100; i++) {
         PERCENT_LABELS[i] = i + "%";
      }
   }
}
