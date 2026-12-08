package tech.templar.features.module.combat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import tech.templar.base.event.Event;
import tech.templar.base.event.UpdateEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Size;

import java.util.Comparator;
import java.util.List;

@ModuleInfo(
   name = "AutoTotem",
   desc = "Автоматически переносит тотем в левую руку при опасности",
   category = Category.Combat
)
public class AutoTotem extends Module {
   public final Size health = new Size("Порог здоровья")
      .mmi(2.0F, 40.0F, 0.1F)
      .defaultValue(4.0F);
   public final Glow crystalCheck = new Glow("Кристаллы").defaultValue(true);
   public final Glow tntCheck = new Glow("TNT").defaultValue(true);
   public final Size tntDistance = new Size("Дистанция до TNT")
      .mmi(0.0F, 50.0F, 0.1F)
      .defaultValue(8.0F);

   private long lastSwapTime;
   private SwapPhase swapPhase = SwapPhase.READY;
   private boolean wasForwardPressed;
   private boolean wasBackPressed;
   private boolean wasLeftPressed;
   private boolean wasRightPressed;
   private boolean wasJumpPressed;
   private boolean keysOverridden;
   private int pendingTotemSlot = -1;

   public AutoTotem() {
      this.tntDistance.setVisible(() -> this.tntCheck.getValue());
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.resetState();
      this.lastSwapTime = 0L;
   }

   @Override
   public void onDisable() {
      this.resetState();
      this.lastSwapTime = 0L;
      super.onDisable();
   }

   @Override
   public void onEvent(Event event) {
      if (!(event instanceof UpdateEvent)) {
         return;
      }

      if (mc.player == null || mc.gameMode == null || mc.level == null) {
         this.resetState();
         return;
      }

      if (mc.gui.screen() != null) {
         this.resetState();
         return;
      }

      if (this.swapPhase == SwapPhase.READY) {
         if (!mc.player.containerMenu.getCarried().isEmpty() || !this.shouldTrigger()) {
            return;
         }

         int totemSlot = this.findBestTotemSlot();
         if (totemSlot == -1) {
            return;
         }

         ItemStack offhand = mc.player.getOffhandItem();
         ItemStack totemStack = mc.player.getInventory().getItem(totemSlot);
         boolean needSwap = !offhand.is(Items.TOTEM_OF_UNDYING)
            || offhand.isEnchanted() && !totemStack.isEnchanted();

         if (needSwap && this.canSwap()) {
            this.saveMovementKeys();
            this.pendingTotemSlot = totemSlot;
            this.swapPhase = SwapPhase.SLOWING_DOWN;
         }
      } else {
         this.processSwap();
      }
   }

   private boolean shouldTrigger() {
      if (mc.player.getCooldowns().isOnCooldown(Items.TOTEM_OF_UNDYING.getDefaultInstance())) {
         return false;
      }

      float elytraBonus = mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA) ? 4.0F : 0.0F;
      float currentHealth = mc.player.getHealth() + mc.player.getAbsorptionAmount();
      if (currentHealth < this.health.getValue() + elytraBonus) {
         return true;
      }

      if (this.crystalCheck.getValue() && this.hasDangerousCrystal()) {
         return true;
      }

      return this.tntCheck.getValue() && this.hasDangerousTnt();
   }

   private boolean hasDangerousCrystal() {
      AABB box = mc.player.getBoundingBox().inflate(5.0);
      List<EndCrystal> crystals = mc.level.getEntitiesOfClass(
         EndCrystal.class,
         box,
         crystal -> mc.player.distanceTo(crystal) < 5.0F && crystal.getY() > mc.player.getEyeY()
      );
      return !crystals.isEmpty();
   }

   private boolean hasDangerousTnt() {
      double distance = this.tntDistance.getValue();
      AABB box = mc.player.getBoundingBox().inflate(distance);
      List<PrimedTnt> tnts = mc.level.getEntitiesOfClass(
         PrimedTnt.class,
         box,
         tnt -> mc.player.distanceTo(tnt) < distance
      );
      return !tnts.isEmpty();
   }

   private int findBestTotemSlot() {
      Inventory inventory = mc.player.getInventory();
      return java.util.stream.IntStream.range(0, 36)
         .mapToObj(slot -> new SlotStack(slot, inventory.getItem(slot)))
         .filter(entry -> entry.stack().is(Items.TOTEM_OF_UNDYING))
         .min(Comparator.comparing(entry -> entry.stack().isEnchanted()))
         .map(SlotStack::slot)
         .orElse(-1);
   }

   private void swapWithOffhand(int inventorySlot) {
      int slotIndex = inventorySlot < 9 ? inventorySlot + 36 : inventorySlot;
      mc.gameMode.handleContainerInput(
         mc.player.containerMenu.containerId,
         slotIndex,
         40,
         ContainerInput.SWAP,
         mc.player
      );
   }

   private boolean canSwap() {
      return System.currentTimeMillis() - this.lastSwapTime >= 200L;
   }

   private void processSwap() {
      switch (this.swapPhase) {
         case SLOWING_DOWN -> {
            this.stopMovementKeys();
            this.keysOverridden = true;
            if (mc.player.isSprinting()) {
               mc.player.setSprinting(false);
            }
            this.swapPhase = SwapPhase.SWAPPING;
         }
         case SWAPPING -> {
            this.swapWithOffhand(this.pendingTotemSlot);
            this.lastSwapTime = System.currentTimeMillis();
            this.swapPhase = SwapPhase.SPEEDING_UP;
         }
         case SPEEDING_UP -> {
            this.restoreMovementKeys();
            this.swapPhase = SwapPhase.FINISHED;
         }
         case FINISHED -> this.resetState();
         case READY -> {
         }
      }
   }

   private void saveMovementKeys() {
      var window = mc.getWindow();
      this.wasForwardPressed = InputConstants.isKeyDown(window, mc.options.keyUp.getDefaultKey().getValue());
      this.wasBackPressed = InputConstants.isKeyDown(window, mc.options.keyDown.getDefaultKey().getValue());
      this.wasLeftPressed = InputConstants.isKeyDown(window, mc.options.keyLeft.getDefaultKey().getValue());
      this.wasRightPressed = InputConstants.isKeyDown(window, mc.options.keyRight.getDefaultKey().getValue());
      this.wasJumpPressed = InputConstants.isKeyDown(window, mc.options.keyJump.getDefaultKey().getValue());
      this.keysOverridden = false;
   }

   private void stopMovementKeys() {
      mc.options.keyUp.setDown(false);
      mc.options.keyDown.setDown(false);
      mc.options.keyLeft.setDown(false);
      mc.options.keyRight.setDown(false);
      mc.options.keyJump.setDown(false);
   }

   private void restoreMovementKeys() {
      if (!this.keysOverridden || mc.getWindow() == null) {
         return;
      }

      var window = mc.getWindow();
      boolean currentForward = InputConstants.isKeyDown(window, mc.options.keyUp.getDefaultKey().getValue());
      boolean currentBack = InputConstants.isKeyDown(window, mc.options.keyDown.getDefaultKey().getValue());
      boolean currentLeft = InputConstants.isKeyDown(window, mc.options.keyLeft.getDefaultKey().getValue());
      boolean currentRight = InputConstants.isKeyDown(window, mc.options.keyRight.getDefaultKey().getValue());
      boolean currentJump = InputConstants.isKeyDown(window, mc.options.keyJump.getDefaultKey().getValue());

      mc.options.keyUp.setDown(this.wasForwardPressed && currentForward);
      mc.options.keyDown.setDown(this.wasBackPressed && currentBack);
      mc.options.keyLeft.setDown(this.wasLeftPressed && currentLeft);
      mc.options.keyRight.setDown(this.wasRightPressed && currentRight);
      mc.options.keyJump.setDown(this.wasJumpPressed && currentJump);
      this.keysOverridden = false;
   }

   private void resetState() {
      if (this.keysOverridden) {
         this.restoreMovementKeys();
      }
      this.swapPhase = SwapPhase.READY;
      this.pendingTotemSlot = -1;
      this.keysOverridden = false;
   }

   private record SlotStack(int slot, ItemStack stack) {
   }

   private enum SwapPhase {
      READY,
      SLOWING_DOWN,
      SWAPPING,
      SPEEDING_UP,
      FINISHED
   }
}
