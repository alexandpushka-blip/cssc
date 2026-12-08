package tech.templar.features.module.player;

import tech.templar.base.event.EventPhase;
import net.minecraft.world.level.block.state.BlockState;
import tech.templar.util.world.BasicThrowUtil;
import tech.templar.base.module.Category;
import tech.templar.base.event.PostMotionEvent;
import tech.templar.base.event.Event;
import tech.templar.base.event.BlockDamageEvent;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.event.SetSpeedEvent;
import tech.templar.util.player.ToolSlotState;

@ModuleInfo(name = "AutoTool", category = Category.Player)
public class AutoTool extends Module {
   public ToolSlotState data;

   @Override
   public void onEnable() {
      super.onEnable();
      this.data = null;
   }

   @Override
   public void onEvent(Event event) {
      if (mc.player != null) {
         int delay = 0;
         if (swapManager.getSwapMode().is("Ground")) {
            delay = 1;
         }

         if (pc.releaseItemTicks > delay && pc.attackticks > delay && pc.itemUseTicks > delay && pc.itemUseOnTicks > delay) {
            if (event instanceof BlockDamageEvent e) {
               if (e.getType() == EventPhase.PRE) {
                  BlockState blockState = mc.level.getBlockState(e.getBlockPos());
                  int slot = BasicThrowUtil.findBestToolForBlock(blockState);
                  if (slot == -1) {
                     return;
                  }

                  if (pc.ticksChangeSlot == 0 && slot == mc.player.getInventory().getSelectedSlot()) {
                     return;
                  }

                  if (slot <= 8) {
                     if (this.data == null || this.data.oldSlot() == -1 || this.data.slotToSpeed() == -1) {
                        this.data = new ToolSlotState(mc.player.getInventory().getSelectedSlot(), slot, blockState);
                     }

                     mc.player.getInventory().setSelectedSlot(slot);
                  }
               } else if (this.data != null && this.data.oldSlot() != -1) {
                  mc.player.getInventory().setSelectedSlot(this.data.oldSlot());
                  this.data = new ToolSlotState(-1, this.data.slotToSpeed(), null);
               }
            }

            if (event instanceof SetSpeedEvent e && this.data != null && this.data.slotToSpeed() != -1 && this.data.blockState() != null) {
               e.setSpeed(BasicThrowUtil.getDestroySpeed(mc.player.getInventory().getItem(this.data.slotToSpeed()), this.data.blockState()));
               if (!mc.player.onGround()) {
                  e.setSpeed(e.getSpeed() / 2.0F);
               }

               this.data = new ToolSlotState(this.data.oldSlot(), -1, null);
            }

            if (event instanceof PostMotionEvent) {
               this.data = null;
            }
         }
      }
   }
}
