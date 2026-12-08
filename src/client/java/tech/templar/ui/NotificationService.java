package tech.templar.ui;
import tech.templar.util.text.ClientText;
import tech.templar.base.module.Category;
import tech.templar.config.Config;
import tech.templar.base.module.Module;
import tech.templar.render.HudIcons;
import tech.templar.features.module.visuals.Removals;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class NotificationService {
   public static final int MAX_VISIBLE = 7;
   public static final long INFO_LIFETIME = 2600L;
   public static final long TOGGLE_LIFETIME = 1700L;
   public static final long OVERFLOW_FADE_MS = 180L;
   public static final CopyOnWriteArrayList<Notification> ACTIVE = new CopyOnWriteArrayList<>();
   public static volatile boolean suppressed;

   public static void setSuppressed(boolean value) {
      suppressed = value;
   }

   public static void add(Notification notification) {
      ACTIVE.removeIf(Notification::isDead);
      ACTIVE.add(0, notification);
      DynamicIslandNotificationQueue.add(notification);
      trimOverflow();
   }

   public static void trimOverflow() {
      for (int i = 7; i < ACTIVE.size(); i++) {
         ACTIVE.get(i).forceOut(180L);
      }
   }

   public static void push(HudIcons.Glyph iconGlyph, String title, String detail, long lifetime) {
      add(new Notification(iconGlyph, title, detail, lifetime));
   }

   public static void push(HudIcons.Glyph iconGlyph, String title, String detail) {
      push(iconGlyph, title, detail, 2600L);
   }

   public static void info(String title, String detail) {
      push(HudIcons.NOTIFICATION, title, detail);
   }

   public static void playerGps(String name) {
      add(Notification.playerGps(name, 2600L));
   }

   public static void moduleToggled(Module module, boolean enabled) {
      if (!suppressed) {
         add(Notification.toggle(categoryGlyph(module.getInfo().category()), module.getInfo().displayName(), enabled, 1700L));
      }
   }

   public static void configLoaded(String name) {
      push(HudIcons.CONFIG, "Config", name + " loaded");
   }

   public static void itemPickup(ItemStack stack) {
      add(Notification.item(stack, ClientText.label("Вы подобрали"), stack.getHoverName().getString(), 2600L));
   }

   public static void totemPopped(String name, boolean enchanted) {
      if (Removals.shouldRemoveTotemPop("notification")) {
         return;
      }

      add(
         Notification.item(new ItemStack(Items.TOTEM_OF_UNDYING), name + ClientText.label(" потерял тотем"), enchanted ? ClientText.label("зачарован") : ClientText.label("не зачарован"), 2600L)
            .withDetailColor(enchanted ? -10491016 : -41121)
      );
   }

   public static void spectateRequest(String name) {
      add(new Notification(HudIcons.SPECTATE, name, ClientText.label("просит о наблюдении"), 2600L));
   }

   public static void equipmentLow(ItemStack stack, String doomLine) {
      add(Notification.item(stack, doomLine, null, 2600L));
   }

   public static HudIcons.Glyph categoryGlyph(Category category) {
      return HudIcons.category(category);
   }

   public static List<Notification> tick() {
      ACTIVE.removeIf(Notification::update);
      trimOverflow();
      return ACTIVE;
   }
}
