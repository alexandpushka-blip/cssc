package tech.templar.util.player;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.ui.ThemeManager;

import net.minecraft.network.chat.Component;

public final class CurrentServer {
   public static Component prefix;
   public static int primary;
   public static int secondary;

   public static Component current() {
      int nextPrimary = ThemeManager.primary();
      int nextSecondary = ThemeManager.secondary();
      if (prefix == null || primary != nextPrimary || secondary != nextSecondary) {
         prefix = CreatePrefixUtil.createPrefix(nextPrimary, nextSecondary);
         primary = nextPrimary;
         secondary = nextSecondary;
      }

      return prefix;
   }
}
