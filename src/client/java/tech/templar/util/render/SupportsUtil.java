package tech.templar.util.render;
import tech.templar.util.text.ClientText;
import tech.templar.util.player.ServerSlot;
import tech.templar.render.BlurAware;
import tech.templar.render.HudIcons;
import tech.templar.ui.NotificationService;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

public final class SupportsUtil implements BlurAware {
   public static final Pattern ONLINE_AFTER_KEYWORD = Pattern.compile(
      "(?iu)(?:онлайн|online|игрок(?:ов|а|и)?|players?|людей|человек|сейчас\\s+игра(?:ет|ют))\\D{0,24}(\\d[\\d\\s.,]*)"
   );
   public static final Pattern ONLINE_BEFORE_KEYWORD = Pattern.compile("(?iu)(?<!\\d)(\\d[\\d\\s.,]*)\\s*(?:игрок(?:ов|а|и)?|players?)(?![\\p{L}])");
   public static final Pattern ONLINE_FRACTION = Pattern.compile("(?<!\\d)(\\d{1,5})\\s*/\\s*(\\d{1,5})(?!\\d)");

   public static boolean supports(String title) {
      if (title == null) {
         return false;
      }

      String value = title.toLowerCase(Locale.ROOT);
      return value.contains("анарх") || value.contains("anarch") || value.contains("гриф") || value.contains("grief");
   }

   public static void selectLowest(AbstractContainerMenu menu, String title) {
      if (mc.player != null && mc.gameMode != null && menu != null && supports(title)) {
         ServerSlot best = null;
         int containerSlots = containerSlots(menu);

         for (int i = 0; i < containerSlots; i++) {
            Slot slot = menu.getSlot(i);
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty() && stack.is(Items.PLAYER_HEAD)) {
               int online = onlineOf(stack);
               if (online >= 0 && (best == null || online < best.online())) {
                  best = new ServerSlot(slot.index, online, serverName(stack));
               }
            }
         }

         if (best == null) {
            CreatePrefixUtil.send(ClientText.label("§cНе удалось определить онлайн §7в описании голов"));
            NotificationService.push(HudIcons.SEARCH, ClientText.label("Поиск сервера"), ClientText.label("Онлайн не найден"));
         } else {
            mc.gameMode.handleContainerInput(menu.containerId, best.slot(), 0, ContainerInput.PICKUP, mc.player);
            CreatePrefixUtil.send(ClientText.label("§7Выбран §f") + best.name() + ClientText.label(" §7— онлайн: §a") + best.online());
            NotificationService.push(HudIcons.SEARCH, ClientText.label("Минимальный онлайн"), best.name() + " • " + best.online() + ClientText.label(" игроков"));
         }
      }
   }

   public static int containerSlots(AbstractContainerMenu menu) {
      int count = 0;

      for (Slot slot : menu.slots) {
         if (mc.player != null && slot.container == mc.player.getInventory()) {
            break;
         }

         count++;
      }

      return count;
   }

   public static int onlineOf(ItemStack stack) {
      ItemLore lore = (ItemLore)stack.get(DataComponents.LORE);
      if (lore != null) {
         for (Component line : lore.lines()) {
            int value = onlineFromLine(line.getString());
            if (value >= 0) {
               return value;
            }
         }
      }

      return onlineFromLine(stack.getHoverName().getString());
   }

   public static int onlineFromLine(String line) {
      if (line != null && !line.isBlank()) {
         String lower = line.toLowerCase(Locale.ROOT).replace(' ', ' ');
         if (!lower.contains("рекорд") && !lower.contains("макс") && !lower.contains("за всё время") && !lower.contains("all-time")) {
            int result = firstNumber(ONLINE_AFTER_KEYWORD.matcher(lower));
            if (result >= 0) {
               return result;
            }

            result = firstNumber(ONLINE_BEFORE_KEYWORD.matcher(lower));
            if (result >= 0) {
               return result;
            }

            Matcher fraction = ONLINE_FRACTION.matcher(lower);
            if (fraction.find()) {
               int current = parseDigits(fraction.group(1));
               int capacity = parseDigits(fraction.group(2));
               if (current >= 0 && capacity >= current) {
                  return current;
               }
            }

            return -1;
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }

   public static int firstNumber(Matcher matcher) {
      return matcher.find() ? parseDigits(matcher.group(1)) : -1;
   }

   public static int parseDigits(String value) {
      if (value == null) {
         return -1;
      }

      String digits = value.replaceAll("\\D", "");
      if (digits.isEmpty()) {
         return -1;
      }

      try {
         long parsed = Long.parseLong(digits);
         return parsed <= 100000L ? (int)parsed : -1;
      } catch (NumberFormatException ignored) {
         return -1;
      }
   }

   public static String serverName(ItemStack stack) {
      String name = stack.getHoverName().getString().trim();
      if (!name.isEmpty() && !name.equalsIgnoreCase("Голова игрока") && !name.equalsIgnoreCase("Player Head")) {
         return name;
      } else {
         return stack.getCount() > 1 ? ClientText.label("Сервер #") + stack.getCount() : ClientText.label("Сервер");
      }
   }
}
