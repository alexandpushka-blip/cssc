package tech.templar.features.module.player;

import tech.templar.base.event.EventPhase;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.features.module.movement.InventoryMove;
import tech.templar.base.setting.ActionType;
import tech.templar.util.system.TaskScheduler;
import tech.templar.util.world.BasicThrowUtil;
import tech.templar.base.setting.Bind;
import tech.templar.base.module.Category;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.Click;
import tech.templar.base.event.Event;
import tech.templar.util.ui.SharedState;
import tech.templar.base.event.GetBindEvent;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.util.net.Mouse;
import tech.templar.base.event.Move;
import tech.templar.base.event.Packet;
import tech.templar.network.SendPacketUtil;
import tech.templar.util.player.SwapItem;
import tech.templar.util.player.SwapKey;
import tech.templar.util.system.Task;

@ModuleInfo(name = "ElytraSwap", category = Category.Player)
public class ElytraSwap extends Module {
   public final SwapKey swapKey = new SwapKey("Кнопка свапа").defaultValue(new Bind(-1, ActionType.TOGGLE));
   public final SwapKey fireworkKey = new SwapKey("Кнопка феерверка").defaultValue(new Bind(-1, ActionType.TOGGLE));
   public final Glow autoFly = new Glow("Авто-взлёт").defaultValue(true);
   public boolean swap;
   public boolean firework;
   public static boolean waitSwapping;
   public boolean jumping;

   @Override
   public void onEvent(Event event) {
      if (mc.player != null && mc.level != null) {
         if (event instanceof GetBindEvent e && e.getBind().getActionType().equals(ActionType.TOGGLE) && mc.gui.screen() == null) {
            if (e.getBind().getKey() == this.swapKey.getValue().getKey()) {
               this.swap = true;
            }

            if (e.getBind().getKey() == this.fireworkKey.getValue().getKey()) {
               this.firework = true;
            }
         }

         if (event instanceof Mouse e && e.getBind().getActionType().equals(ActionType.TOGGLE) && mc.gui.screen() == null) {
            if (e.getBind().getKey() == this.swapKey.getValue().getKey()) {
               this.swap = true;
            }

            if (e.getBind().getKey() == this.fireworkKey.getValue().getKey()) {
               this.firework = true;
            }
         }

         if (event instanceof Move e) {
            this.jumping = this.autoFly.getValue() && applyAutoFlyJump(e, this.jumping);
         }

         if (event instanceof Click e
            && mc.gui.screen() instanceof InventoryScreen
            && this.jumping
            && e.getType() == EventPhase.PRE
            && pc.viaVersionProtocol() >= 768
            && (Templar.getInstance().getModuleManager().find(InventoryMove.class) == null || !Templar.getInstance().getModuleManager().find(InventoryMove.class).isEnabled())) {
            TaskScheduler.addTask(new Task(() -> 1, () -> {
               Click.skip = true;
               mc.gameMode.handleContainerInput(e.getContainerId(), e.getSlot(), e.getButton(), e.getContainerInput(), mc.player);
            }));
            e.cancel();
         }

         if (event instanceof Packet e
            && e.getPacket() instanceof ServerboundContainerClosePacket p
            && mc.gui.screen() instanceof InventoryScreen
            && this.jumping
            && pc.viaVersionProtocol() >= 768) {
            TaskScheduler.addTask(new Task(() -> 2, () -> 1, () -> SendPacketUtil.sendSilentPacket(p)));
            e.cancel();
         }

         if (event instanceof TickEvent) {
            if (this.swap) {
               this.swap = false;
               if (mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA) {
                  swap(SwapItem.CHESTPLATE);
               } else {
                  swap(SwapItem.ELYTRA);
               }
            }

            if (!mc.player.isFallFlying() || mc.player.onGround()) {
               this.firework = false;
               return;
            }

            if (!this.firework) {
               return;
            }

            BasicThrowUtil.legitThrow(Items.FIREWORK_ROCKET);
            this.firework = false;
         }

         if (event instanceof Packet e) {
            if (e.getPacket() instanceof ClientboundContainerSetContentPacket packet && !BasicThrowUtil.items.isEmpty()) {
               if (SharedState.elytraSwapCounter >= 2.0F) {
                  BasicThrowUtil.items = NonNullList.withSize(36, ItemStack.EMPTY);
                  return;
               }

               int совпадений = 0;

               for (int i = 0; i < 36; i++) {
                  int value = i + 9;
                  if (((ItemStack)packet.items().get(value))
                     .getItem()
                     .equals(((ItemStack)BasicThrowUtil.items.get(value >= 36 ? value - 36 : value)).getItem())) {
                     совпадений++;
                  }
               }

               if (совпадений >= 36
                  || совпадений >= 34 && (((ItemStack)packet.items().getLast()).getItem().equals(Items.FIREWORK_ROCKET) || SharedState.elytraSwapCounter == 0.0F)) {
                  if (совпадений >= 36
                     || совпадений >= 34 && SharedState.elytraSwapCounter == 0.0F && !((ItemStack)packet.items().getLast()).getItem().equals(Items.FIREWORK_ROCKET)) {
                     SharedState.elytraSwapCounter++;
                  }

                  e.cancel();
               }
            }

            if (e.getPacket() instanceof ClientboundContainerSetSlotPacket packet && SharedState.elytraSwapCounter == 0.0F && packet.getItem().getItem() == Items.FIREWORK_ROCKET
               )
             {
               e.cancel();
            }
         }
      }
   }

   public static boolean applyAutoFlyJump(Move event) {
      return applyAutoFlyJump(event, false);
   }

   public static boolean applyAutoFlyJump(Move event, boolean jumpingState) {
      if (mc.player != null && mc.level != null && mc.player.input != null && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
         boolean fallFlying = mc.player.isFallFlying();
         if ((!mc.player.input.keyPresses.jump() || (mc.player.isFallFlying() || !mc.player.canGlide() || mc.player.isInWater()) && !fallFlying)
            && (mc.player.onGround() || pc.elytraExistsTicks > 3)) {
            if (TaskScheduler.checkTasksPostMotion() && TaskScheduler.checkTasks() && !mc.player.isInWater()) {
               double effectiveJumpHeight = mc.player.maxUpStep();
               Vec3 allowedMovement = mc.player.collide(new Vec3(0.0, effectiveJumpHeight, 0.0));
               if (allowedMovement.y < 0.5) {
                  return false;
               }

               if (mc.player.isFallFlying() || !mc.player.canGlide() || mc.player.isInWater() || pc.elytraExistsTicks > 3) {
                  event.setJump(true);
               }

               return true;
            } else {
               return false;
            }
         } else {
            event.setJump(false);
            return jumpingState;
         }
      } else {
         return false;
      }
   }

   public static boolean swap(SwapItem swapItem) {
      if (mc.player != null && mc.gameMode != null) {
         int slot = swapItem == SwapItem.ELYTRA ? BasicThrowUtil.findBestElytraSlot() : BasicThrowUtil.findBestChestplateSlot();
         ItemStack stack = mc.player.getItemBySlot(EquipmentSlot.CHEST);
         Item equipped = stack.getItem();
         if (!waitSwapping
            && slot != -1
            && (
               swapItem != SwapItem.CHESTPLATE
                  || equipped != Items.NETHERITE_CHESTPLATE
                     && equipped != Items.DIAMOND_CHESTPLATE
                     && equipped != Items.IRON_CHESTPLATE
                     && equipped != Items.GOLDEN_CHESTPLATE
                     && equipped != Items.CHAINMAIL_CHESTPLATE
                     && equipped != Items.LEATHER_CHESTPLATE
            )
            && (swapItem != SwapItem.ELYTRA || equipped != Items.ELYTRA)) {
            boolean isHotbar = slot >= 36 && slot <= 44;
            if (isHotbar) {
               swapManager.swap(0, 6, slot - 36, ContainerInput.SWAP);
            } else {
               swapManager.swap(
                  0,
                  slot,
                  8,
                  ContainerInput.SWAP,
                  true,
                  () -> swapManager.swap(0, 6, 8, ContainerInput.SWAP, true, () -> swapManager.swap(0, slot, 8, ContainerInput.SWAP))
               );
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.swap = false;
      this.firework = false;
      waitSwapping = false;
   }
}
