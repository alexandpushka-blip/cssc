package tech.templar.base.setting;
import tech.templar.config.ConfigUtil;
import tech.templar.ui.RegisterNativeScreenUtil;
import tech.templar.ui.Screen;
import tech.templar.util.ui.Entry;
import tech.templar.util.ui.Page;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

public final class PagedSettingsScreen extends net.minecraft.client.gui.screens.Screen {
   public final net.minecraft.client.gui.screens.Screen vanilla;
   public final net.minecraft.client.gui.screens.Screen previous;
   public final List<Entry> entries = new ArrayList<>();

   public PagedSettingsScreen(net.minecraft.client.gui.screens.Screen vanilla, net.minecraft.client.gui.screens.Screen previous) {
      super(Component.translatable("templar.settings.mods"));
      this.vanilla = vanilla;
      this.previous = previous;
   }

   public void init() {
      this.entries.clear();

      for (Page page : availablePages(this.vanilla)) {
         net.minecraft.client.gui.components.Button button = net.minecraft.client.gui.components.Button.builder(page.label(), ignored -> {
            try {
               net.minecraft.client.gui.screens.Screen requested = page.factory().apply(this);
               if (requested != null) {
                  this.minecraft.gui.setScreen(requested);
               }
            } catch (RuntimeException | LinkageError error) {
               LoggerFactory.getLogger("TemplarSettings").warn("Cannot open settings page {}", page.id(), error);
            }
         }).build();
         Entry entry = new Entry(page.label(), button, null, "");
         entry.english = page.id();
         this.entries.add(entry);
         this.addRenderableWidget(button);
      }
   }

   public static List<Page> availablePages(net.minecraft.client.gui.screens.Screen vanilla) {
      LinkedHashMap<String, Page> pages = new LinkedHashMap<>();

      for (String id : ConfigUtil.availableTabs()) {
         pages.put(id.replace('_', '-'), new Page(id, Component.literal(ConfigUtil.tabName(id)), parent -> new SettingsTabScreen(vanilla, id)));
      }

      for (Page page : RegisterNativeScreenUtil.pages()) {
         pages.put(page.id(), page);
      }

      for (Page page : SettingsPages.pages()) {
         pages.putIfAbsent(page.id(), page);
      }

      return List.copyOf(pages.values());
   }

   public void onClose() {
      this.minecraft.gui.setScreen(this.previous);
   }

   static {
      RegisterNativeScreenUtil.registerLayout(PagedSettingsScreen.class, screen -> screen.entries);
   }
}
