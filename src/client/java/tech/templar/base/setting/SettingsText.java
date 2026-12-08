package tech.templar.base.setting;

import net.minecraft.network.chat.Component;

public final class SettingsText {
   public static Component back() {
      return Component.translatable("gui.back");
   }

   public static Component search() {
      return Component.translatable("templar.settings.search");
   }
}
