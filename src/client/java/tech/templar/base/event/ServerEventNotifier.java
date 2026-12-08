package tech.templar.base.event;
import tech.templar.util.text.ClientText;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.Packet;
import tech.templar.base.event.PacketDirection;
import tech.templar.render.BlurAware;
import tech.templar.ui.NotificationService;

import java.util.regex.Pattern;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ServerEventNotifier implements Listener, BlurAware {
   public static final ServerEventNotifier INSTANCE = new ServerEventNotifier();
   public static final Pattern SPEC_PATTERN = Pattern.compile("(?:^|[^a-zA-Zа-яА-ЯёЁ0-9])?(spec|спек|cgtr|spec cgtr|спек cgtr)(?:[^a-zA-Zа-яА-ЯёЁ0-9]|$)", 66);
   public final boolean[] armorNotified = new boolean[4];

   public ServerEventNotifier() {
      EventBus.register(this);
   }

   public static void bootstrap() {
   }

   @Override
   public void onEvent(Event event) {
      if (mc.player != null && mc.level != null) {
         if (event instanceof Packet e && e.getType() == PacketDirection.RECEIVE) {
            this.onPacket(e.getPacket());
         } else if (event instanceof TickEvent) {
            this.checkArmor();
         }
      }
   }

   public void onPacket(net.minecraft.network.protocol.Packet<?> packet) {
      if (packet instanceof ClientboundTakeItemEntityPacket take) {
         if (take.getPlayerId() == mc.player.getId()) {
            if (mc.level.getEntity(take.getItemId()) instanceof ItemEntity item) {
               ItemStack stack = item.getItem();
               if (!stack.isEmpty()) {
                  if (!stack.getHoverName().getSiblings().isEmpty() || stack.is(Items.ELYTRA)) {
                     NotificationService.itemPickup(stack.copy());
                  }
               }
            }
         }
      } else if (packet instanceof ClientboundEntityEventPacket status && status.getEventId() == 35) {
         if (status.getEntity(mc.level) instanceof Player player && player != mc.player) {
            ItemStack main = player.getMainHandItem();
            ItemStack offhand = player.getOffhandItem();
            boolean enchanted = main.is(Items.TOTEM_OF_UNDYING) ? main.isEnchanted() : offhand.is(Items.TOTEM_OF_UNDYING) && offhand.isEnchanted();
            NotificationService.totemPopped(player.getScoreboardName(), enchanted);
         }
      } else {
         if (packet instanceof ClientboundSystemChatPacket chat) {
            String content = chat.content().getString();
            if (!SPEC_PATTERN.matcher(content).find()) {
               return;
            }

            for (Player player : mc.level.players()) {
               String name = player.getScoreboardName();
               if (content.contains(name)) {
                  NotificationService.spectateRequest(name);
               }
            }
         }
      }
   }

   public void checkArmor() {
      this.check(0, EquipmentSlot.HEAD, ClientText.label("Вашей шляпе скоро пизда"));
      this.check(1, EquipmentSlot.CHEST, ClientText.label("Вашему грудаку скоро пизда"));
      this.check(2, EquipmentSlot.LEGS, ClientText.label("Вашим поножам скоро пизда"));
      this.check(3, EquipmentSlot.FEET, ClientText.label("Вашим ботинкам скоро пизда"));
   }

   public void check(int index, EquipmentSlot slot, String doomLine) {
      ItemStack stack = mc.player.getItemBySlot(slot);
      boolean low = !stack.isEmpty() && stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() < stack.getMaxDamage() / 5;
      if (low && !this.armorNotified[index]) {
         NotificationService.equipmentLow(stack.copy(), doomLine);
      }

      this.armorNotified[index] = low;
   }
}
