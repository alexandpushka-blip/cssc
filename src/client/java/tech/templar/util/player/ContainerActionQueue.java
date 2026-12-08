package tech.templar.util.player;
import tech.templar.util.misc.Mode;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.TickEvent;
import tech.templar.render.BlurAware;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

public final class ContainerActionQueue implements Listener, BlurAware {
   public static final int PER_TICK = 3;
   public static ContainerActionQueue instance;
   public Mode mode;
   public int containerId = -1;
   public final IntSet done = new IntOpenHashSet();

   public ContainerActionQueue() {
      EventBus.register(this);
   }

   public static ContainerActionQueue get() {
      if (instance == null) {
         instance = new ContainerActionQueue();
      }

      return instance;
   }

   public static void start(Mode mode, int containerId) {
      ContainerActionQueue self = get();
      self.mode = mode;
      self.containerId = containerId;
      self.done.clear();
   }

   public static boolean isRunning() {
      return instance != null && instance.mode != null;
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof TickEvent && this.mode != null) {
         if (mc.player != null && mc.gameMode != null) {
            AbstractContainerMenu menu = mc.player.containerMenu;
            if (menu != null && menu.containerId == this.containerId) {
               boolean drop = this.mode == Mode.DROP_CONTAINER || this.mode == Mode.DROP_INVENTORY;

               for (int n = 0; n < 3; n++) {
                  int slotId = this.nextSlot(menu);
                  if (slotId == -1) {
                     this.stop();
                     return;
                  }

                  this.done.add(slotId);
                  mc.gameMode.handleContainerInput(this.containerId, slotId, drop ? 1 : 0, drop ? ContainerInput.THROW : ContainerInput.QUICK_MOVE, mc.player);
               }
            } else {
               this.stop();
            }
         } else {
            this.stop();
         }
      }
   }

   public int nextSlot(AbstractContainerMenu menu) {
      for (int i = 0; i < menu.slots.size(); i++) {
         if (!this.done.contains(i)) {
            Slot slot = (Slot)menu.slots.get(i);
            if (slot.hasItem()) {
               boolean playerSlot = slot.container == mc.player.getInventory();

               boolean match = switch (this.mode) {
                  case TAKE, DROP_CONTAINER -> !playerSlot;
                   case STORE -> playerSlot && slot.getContainerSlot() < 36;
                   case DROP_INVENTORY -> playerSlot;
               };
               if (match) {
                  return i;
               }
            }
         }
      }

      return -1;
   }

   public void stop() {
      this.mode = null;
      this.containerId = -1;
      this.done.clear();
   }
}
