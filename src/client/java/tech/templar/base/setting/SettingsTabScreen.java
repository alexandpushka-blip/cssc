package tech.templar.base.setting;
import tech.templar.config.ConfigUtil;
import tech.templar.ui.Screen;
import tech.templar.util.ui.Entry;
import tech.templar.util.render.More;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;

public final class SettingsTabScreen extends net.minecraft.client.gui.screens.Screen {
   public final net.minecraft.client.gui.screens.Screen vanilla;
   public final String tab;
   public List<Entry> entries;
   public final List<More> actions = new ArrayList<>();

   public SettingsTabScreen(net.minecraft.client.gui.screens.Screen vanilla, String tab) {
      super(Component.translatable("options.videoTitle"));
      this.vanilla = vanilla;
      this.tab = tab;
   }

   public void init() {
      this.entries = ConfigUtil.entries(this.tab, this);
      this.actions.clear();
      this.actions.add(this.action(Component.translatable("templar.settings.undo"), () -> {
         ConfigUtil.undo();
         this.rebuildWidgets();
      }));
      this.actions.add(this.action(Component.translatable("templar.settings.apply"), () -> {
         ConfigUtil.apply();
         this.rebuildWidgets();
      }));

      for (Entry entry : this.entries) {
         if (entry.delegate != null) {
            this.addRenderableWidget(entry.delegate);
         }
      }

      SettingsTabScreen settingsTabScreen = this;
      this.actions.forEach(x$0 -> settingsTabScreen.addRenderableWidget(x$0));
   }

   public More action(Component title, Runnable action) {
      return new More(new Entry(title, net.minecraft.client.gui.components.Button.builder(title, button -> action.run()).build(), null, ""));
   }

   public void onClose() {
      if (!ConfigUtil.changed()) {
         this.minecraft.gui.setScreen(this.vanilla);
      } else {
         this.minecraft
            .gui
            .setScreen(
               new ConfirmScreen(
                  apply -> {
                     if (apply) {
                        ConfigUtil.apply();
                        this.minecraft.gui.setScreen(this.vanilla);
                     } else {
                        this.minecraft.gui.setScreen(this);
                     }
                  },
                  Component.translatable("templar.settings.unsaved_title"),
                  Component.translatable("templar.settings.unsaved"),
                  Component.translatable("templar.settings.apply_close"),
                  Component.translatable("templar.settings.continue_editing")
               )
            );
      }
   }

   public net.minecraft.client.gui.screens.Screen vanilla() {
      return this.vanilla;
   }

   public String tabName() {
      return ConfigUtil.tabName(this.tab);
   }

   public String tabId() {
      return this.tab;
   }

   public List<Entry> entries() {
      return this.entries;
   }

   public List<More> actions() {
      return this.actions;
   }
}
