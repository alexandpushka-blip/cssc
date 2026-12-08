package tech.templar.features.module.misc;

import tech.templar.base.event.EventPhase;
import net.minecraft.world.item.Item;
import net.minecraft.world.inventory.ContainerInput;
import com.mojang.blaze3d.platform.InputConstants;
import tech.templar.base.module.Category;
import tech.templar.base.event.Click;
import tech.templar.base.event.Event;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.Size;

@ModuleInfo(name = "ItemScroller", category = Category.Misc, desc = "Shift + ЛКМ: перенос стаков; Ctrl + Shift + Q: выбросить все предметы того же типа")
public class ItemScroller extends Module {
   public final Size delay = new Size("Delay").mmi(0.0F, 500.0F, 1.0F).defaultValue(80.0F);
   public boolean pauseListening = false;

   @Override
   public void onEvent(Event event) {
      if (event instanceof Click click && click.getType() == EventPhase.PRE) {
         this.onClick(click);
      }
   }

   // NOTE: Vineflower crashed on this method (internal error); reconstructed by hand from the bytecode.
   public void onClick(Click click) {
      if (mc.player == null || mc.gameMode == null) {
         return;
      }

      if ((this.isKeyPressed(340) || this.isKeyPressed(344))
         && (this.isKeyPressed(341) || this.isKeyPressed(345))
         && click.getContainerInput() == ContainerInput.THROW
         && !this.pauseListening) {
         if (click.getSlot() < 0 || click.getSlot() >= mc.player.containerMenu.slots.size()) {
            return;
         }

         Item item = mc.player.containerMenu.slots.get(click.getSlot()).getItem().getItem();
         this.pauseListening = true;

         try {
            for (int i = 0; i < mc.player.containerMenu.slots.size(); i++) {
               if (mc.player.containerMenu.slots.get(i).getItem().getItem() == item) {
                  mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, i, 1, ContainerInput.THROW, mc.player);
               }
            }
         } finally {
            this.pauseListening = false;
         }
      }
   }

   public boolean isKeyPressed(int key) {
      return InputConstants.isKeyDown(mc.getWindow(), key);
   }
}
