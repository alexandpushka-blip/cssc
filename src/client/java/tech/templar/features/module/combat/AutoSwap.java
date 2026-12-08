package tech.templar.features.module.combat;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import tech.templar.base.event.Event;
import tech.templar.base.event.GetBindEvent;
import tech.templar.base.event.SkipEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.ActionType;
import tech.templar.base.setting.Bind;
import tech.templar.base.setting.ColorMode;
import tech.templar.util.net.Mouse;
import tech.templar.util.player.SwapKey;
import tech.templar.util.world.BasicThrowUtil;

@ModuleInfo(name = "AutoSwap", category = Category.Combat)
public final class AutoSwap extends Module {
   public final SwapKey swapKey = new SwapKey("Кнопка свапа").defaultValue(new Bind(-1, ActionType.TOGGLE));
   public final ColorMode first = new ColorMode("Что")
      .values("Шар", "Талисман", "Тотем бессмертия", "Геплы", "Щит", "Руна")
      .defaultValue("Шар");
   public final ColorMode second = new ColorMode("На что")
      .values("Шар", "Талисман", "Тотем бессмертия", "Геплы", "Щит", "Руна")
      .defaultValue("Талисман");
   private boolean swapPending;

   @Override
   public void onDisable() {
      this.swapPending = false;
      super.onDisable();
   }

   @Override
   public void onEvent(Event event) {
      if (mc.player == null) return;
      if (event instanceof GetBindEvent bind) {
         this.handleBind(bind.getBind());
      } else if (event instanceof Mouse mouse) {
         this.handleBind(mouse.getBind());
      } else if (event instanceof SkipEvent) {
         this.doSimpleSwap();
      }
   }

   private void handleBind(Bind bind) {
      if (bind.getKey() != -1 && bind.getActionType() == ActionType.TOGGLE
         && bind.getKey() == this.swapKey.getValue().getKey() && mc.gui.screen() == null) {
         this.swapPending = true;
      }
   }

   private void doSimpleSwap() {
      if (!this.swapPending) return;
      this.swapPending = false;
      Item firstItem = itemOf(this.first.getValue());
      Item secondItem = itemOf(this.second.getValue());
      if (firstItem == null || secondItem == null || firstItem == secondItem) return;
      Item wanted = mc.player.getOffhandItem().is(firstItem) ? secondItem : firstItem;
      int slot = BasicThrowUtil.find(wanted, 0, 36);
      if (slot != -1) {
         if (slot <= 8) {
            swapManager.swap(0, 45, slot, net.minecraft.world.inventory.ContainerInput.SWAP);
         } else {
            swapManager.swap(0, slot, 40, net.minecraft.world.inventory.ContainerInput.SWAP);
         }
      }
   }

   public static Item itemOf(String name) {
      return switch (name == null ? "" : name) {
         case "Шар" -> Items.PLAYER_HEAD;
         case "Талисман", "Тотем бессмертия" -> Items.TOTEM_OF_UNDYING;
         case "Геплы" -> Items.GOLDEN_APPLE;
         case "Щит" -> Items.SHIELD;
         case "Руна" -> Items.POPPED_CHORUS_FRUIT;
         default -> null;
      };
   }
}
