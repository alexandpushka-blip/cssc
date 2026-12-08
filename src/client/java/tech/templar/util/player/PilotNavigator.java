package tech.templar.util.player;
import tech.templar.util.text.ClientText;
import tech.templar.util.combat.Action;
import tech.templar.util.net.Sprint;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.util.world.BasicThrowUtil;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventBus;
import tech.templar.base.event.Listener;
import tech.templar.base.event.Move;
import tech.templar.base.event.Click;
import tech.templar.base.event.Hotbar;
import tech.templar.base.event.PreMotionEvent;
import tech.templar.base.event.SkipEvent;
import tech.templar.base.event.UpdateEvent;
import tech.templar.network.SendPacketUtil;
import tech.templar.render.BlurAware;
import tech.templar.world.Block;
import tech.templar.world.Rotation;
import tech.templar.world.RotationHandler;

import net.minecraft.ChatFormatting;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class PilotNavigator implements Listener, BlurAware {
   public static final PilotNavigator INSTANCE = new PilotNavigator();
   public static final double ARRIVAL_DISTANCE = 10.0;
   public static final int MIN_ROCKET_INTERVAL = 65;
   public static final int ECONOMY_ROCKET_INTERVAL = 120;
   public static final double TARGET_ALTITUDE = 100.0;
   public static final double GLIDE_FLOOR = 45.0;
   public static final double TARGET_GLIDE_SPEED = 1.5;
   public static final float MAX_PITCH_STEP = 1.2F;
   public static final float YAW_SPEED = 9.0F;
   public static final float PITCH_SPEED = 5.0F;
   public static final int ROTATION_PRIORITY = 90000;
   public boolean active;
   public double targetX;
   public double targetZ;
   public int lastFireworkTick = Integer.MIN_VALUE;
   public int lastTakeoffAttempt = Integer.MIN_VALUE;
   public int lastEquipAttempt = Integer.MIN_VALUE;
   public boolean pendingRocket;
   public boolean pendingSprintReset;
   public boolean warnedNoRockets;
   public int previousSelectedSlot = -1;
   public int rocketHotbarSlot = -1;
   public int swappedInventorySlot = -1;
   public ItemStack displacedStack = ItemStack.EMPTY;
   public boolean inventorySwapped;
   public boolean climbing = true;
   public float smoothPitch;
   public int cachedClearanceTick = Integer.MIN_VALUE;
   public double cachedClearance;

   public PilotNavigator() {
      EventBus.register(this);
   }

   public boolean isActive() {
      return this.active;
   }

   public void start(double x, double z) {
      if (this.active && mc.player != null && mc.gameMode != null) {
         this.restoreHeldItem();
      }

      this.targetX = Mth.clamp(x, -3.0E7, 3.0E7);
      this.targetZ = Mth.clamp(z, -3.0E7, 3.0E7);
      this.active = true;
      this.lastFireworkTick = Integer.MIN_VALUE;
      this.lastTakeoffAttempt = Integer.MIN_VALUE;
      this.lastEquipAttempt = Integer.MIN_VALUE;
      this.pendingRocket = false;
      this.pendingSprintReset = false;
      this.warnedNoRockets = false;
      this.previousSelectedSlot = mc.player == null ? -1 : mc.player.getInventory().getSelectedSlot();
      this.rocketHotbarSlot = -1;
      this.swappedInventorySlot = -1;
      this.displacedStack = ItemStack.EMPTY;
      this.inventorySwapped = false;
      this.climbing = true;
      this.smoothPitch = mc.player == null ? 0.0F : mc.player.getXRot();
      this.cachedClearanceTick = Integer.MIN_VALUE;
      if (mc.player != null && mc.gameMode != null) {
         this.ensureRocketInMainHand();
      }

      CreatePrefixUtil.send(
         ChatFormatting.GRAY
            + ClientText.label("Автопилот запущен к ")
            + ChatFormatting.WHITE
            + "X: "
            + formatCoordinate(this.targetX)
            + " Z: "
            + formatCoordinate(this.targetZ)
            + ChatFormatting.GRAY
            + ClientText.label(". Shift — аварийная остановка")
      );
   }

   public void stop() {
      this.stop(ClientText.label("Автопилот выключен"));
   }

   @Override
   public void onEvent(Event event) {
      if (this.active) {
         if (mc.player != null && mc.level != null && mc.gameMode != null) {
            if (event instanceof Sprint sprint && (this.pendingRocket || !mc.player.isFallFlying())) {
               sprint.setSprinting(false);
            } else if (event instanceof Hotbar hotbar && this.rocketHotbarSlot != -1) {
               hotbar.cancel();
            } else if (event instanceof Move input) {
               this.handleInput(input);
            } else if (event instanceof UpdateEvent) {
               this.updateRotation();
            } else if (event instanceof SkipEvent) {
               this.updatePilot();
            } else if (event instanceof PreMotionEvent) {
               this.usePendingRocket();
            }
         } else {
            this.clearState();
         }
      }
   }

   public void handleInput(Move input) {
      if (input.isSneak()) {
         this.stop(ClientText.label("Автопилот остановлен вручную"));
      } else {
         if (!mc.player.isFallFlying()) {
            input.setJump(true);
            input.setSprint(false);
         }
      }
   }

   public void updatePilot() {
      if (mc.player.isDeadOrDying()) {
         this.stop(ClientText.label("Автопилот остановлен: игрок погиб"));
      } else {
         double distance = this.horizontalDistance();
         if (distance <= 10.0) {
            this.stop(ClientText.label("Точка достигнута"));
         } else {
            ItemStack chest = mc.player.getItemBySlot(EquipmentSlot.CHEST);
            if (!chest.is(Items.ELYTRA)) {
               this.equipElytra();
            } else if (chest.getMaxDamage() > 0 && chest.getMaxDamage() - chest.getDamageValue() <= 1) {
               this.stop(ClientText.label("Автопилот остановлен: элитры сломаны"));
            } else {
               this.ensureRocketInMainHand();
               if (!mc.player.isFallFlying()) {
                  this.tryTakeoff();
               } else {
                  if (this.shouldUseRocket(distance)) {
                     this.requestRocket();
                  }
               }
            }
         }
      }
   }

   public void equipElytra() {
      int tick = mc.player.tickCount;
      if (this.lastEquipAttempt == Integer.MIN_VALUE || tick - this.lastEquipAttempt >= 20) {
         if (BasicThrowUtil.findBestElytraSlot() == -1) {
            this.stop(ClientText.label("Автопилот остановлен: элитры не найдены"));
         } else {
            mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, BasicThrowUtil.findBestElytraSlot(), 0, ContainerInput.QUICK_MOVE, mc.player);
            this.lastEquipAttempt = tick;
         }
      }
   }

   public void tryTakeoff() {
      int tick = mc.player.tickCount;
      if (this.lastTakeoffAttempt == Integer.MIN_VALUE || tick - this.lastTakeoffAttempt >= 2) {
         if (!mc.player.onGround()) {
            if (mc.player.tryToStartFallFlying()) {
               SendPacketUtil.sendPacket(
                  new ServerboundPlayerCommandPacket(mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.START_FALL_FLYING)
               );
            }

            this.lastTakeoffAttempt = tick;
         }
      }
   }

   public void updateRotation() {
      double dx = this.targetX - mc.player.getX();
      double dz = this.targetZ - mc.player.getZ();
      if (!(dx * dx + dz * dz < 1.0E-4)) {
         float yaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
         float pitch;
         if (mc.player.isFallFlying()) {
            float desired = this.choosePitch(dx, dz);
            float delta = Mth.clamp(desired - this.smoothPitch, -1.2F, 1.2F);
            this.smoothPitch = Mth.clamp(this.smoothPitch + delta, -60.0F, 60.0F);
            pitch = this.smoothPitch;
         } else {
            this.smoothPitch = 0.0F;
            pitch = 0.0F;
         }

         RotationHandler.update(new Rotation(yaw, pitch), 9.0F, 5.0F, 180.0F, 180.0F, 1, 90000, false);
      }
   }

   public float choosePitch(double dx, double dz) {
      double distance = Math.sqrt(dx * dx + dz * dz);
      double speed = this.horizontalSpeed();
      double clearance = this.groundClearance(160.0);
      double obstacle = this.forwardObstacleDistance(dx, dz, Math.min(48.0, distance));
      if (obstacle < 40.0) {
         float urgency = (float)(1.0 - obstacle / 40.0);
         return -Mth.clamp(38.0F * urgency * urgency, 0.0F, 38.0F);
      }

      if (clearance < 20.0) {
         float urgency = (float)(1.0 - clearance / 20.0);
         return -Mth.clamp(34.0F * urgency, 4.0F, 34.0F);
      }

      if (distance < 90.0) {
         float t = (float)Mth.clamp(1.0 - distance / 90.0, 0.0, 1.0);
         return Mth.lerp(t, 2.0F, 22.0F);
      }

      if (this.climbing && clearance >= 100.0) {
         this.climbing = false;
      } else if (!this.climbing && clearance <= 45.0) {
         this.climbing = true;
      }

      if (this.climbing) {
         float speedFactor = (float)Mth.clamp((speed - 0.55) / 1.15, 0.0, 1.0);
         float base = Mth.lerp(speedFactor, 6.0F, 26.0F);
         float ease = (float)Mth.clamp((100.0 - clearance) / 30.0, 0.0, 1.0);
         return -base * ease;
      }

      double speedError = 1.5 - speed;
      float pitch = (float)Mth.clamp(speedError * 14.0, -10.0, 16.0);
      if (clearance > 80.0) {
         pitch += 2.0F;
      }

      return Mth.clamp(pitch, -12.0F, 18.0F);
   }

   public boolean shouldUseRocket(double distance) {
      if (!this.pendingRocket && !mc.player.isUsingItem() && !(distance < 40.0)) {
         int tick = mc.player.tickCount;
         int sinceRocket = this.lastFireworkTick == Integer.MIN_VALUE ? Integer.MAX_VALUE : tick - this.lastFireworkTick;
         if (sinceRocket < 65) {
            return false;
         } else {
            double speed = this.horizontalSpeed();
            double clearance = this.groundClearance(160.0);
            double dx = this.targetX - mc.player.getX();
            double dz = this.targetZ - mc.player.getZ();
            double obstacle = this.forwardObstacleDistance(dx, dz, Math.min(32.0, distance));
            if (obstacle < 14.0) {
               return true;
            } else if (clearance < 12.0 && mc.player.getDeltaMovement().y <= 0.05) {
               return true;
            } else if (!this.climbing) {
               return speed < 0.8250000000000001;
            } else if (speed < 0.8) {
               return true;
            } else {
               return speed < 1.2 && mc.player.getDeltaMovement().y < 0.0 ? true : sinceRocket >= 120 && speed < 1.5;
            }
         }
      } else {
         return false;
      }
   }

   public void requestRocket() {
      if (!this.hasAnyRocket()) {
         if (!this.warnedNoRockets) {
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Автопилот: ") + ChatFormatting.RED + ClientText.label("фейерверки закончились, продолжаю планировать"));
            this.warnedNoRockets = true;
         }
      } else {
         this.pendingRocket = true;
         this.pendingSprintReset = true;
      }
   }

   public void usePendingRocket() {
      if (this.pendingRocket) {
         if (!mc.player.isFallFlying() || mc.player.isUsingItem()) {
            this.pendingRocket = false;
            this.pendingSprintReset = false;
         } else if (!this.pendingSprintReset && !pc.sprinting) {
            if (!mc.player.getMainHandItem().is(Items.FIREWORK_ROCKET)) {
               this.pendingRocket = false;
            } else {
               if (mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND) instanceof Success success) {
                  if (success.swingSource() == SwingSource.CLIENT) {
                     mc.player.swing(InteractionHand.MAIN_HAND);
                  }

                  mc.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
                  this.lastFireworkTick = mc.player.tickCount;
               }

               this.pendingRocket = false;
            }
         } else {
            if (pc.sprinting) {
               SendPacketUtil.sendPacket(
                  new ServerboundPlayerCommandPacket(mc.player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.STOP_SPRINTING)
               );
               swapManager.sprintingTicks = Math.max(swapManager.sprintingTicks, 2);
            }

            this.pendingSprintReset = false;
         }
      }
   }

   public boolean hasAnyRocket() {
      return mc.player.getMainHandItem().is(Items.FIREWORK_ROCKET)
         || mc.player.getOffhandItem().is(Items.FIREWORK_ROCKET)
         || BasicThrowUtil.find(Items.FIREWORK_ROCKET) != -1;
   }

   public boolean ensureRocketInMainHand() {
      if (mc.player.getMainHandItem().is(Items.FIREWORK_ROCKET)) {
         this.rocketHotbarSlot = mc.player.getInventory().getSelectedSlot();
         return true;
      } else if (this.rocketHotbarSlot >= 0 && this.rocketHotbarSlot < 9 && mc.player.getInventory().getItem(this.rocketHotbarSlot).is(Items.FIREWORK_ROCKET)) {
         this.selectHotbarSlot(this.rocketHotbarSlot);
         return true;
      } else {
         int hotbarSlot = BasicThrowUtil.find(Items.FIREWORK_ROCKET, 0, 9);
         if (hotbarSlot != -1) {
            this.rocketHotbarSlot = hotbarSlot;
            this.selectHotbarSlot(hotbarSlot);
            return true;
         } else if (this.inventorySwapped && !this.restoreInventorySwap()) {
            return false;
         } else {
            int inventorySlot = BasicThrowUtil.find(Items.FIREWORK_ROCKET, 9, 36);
            if (inventorySlot != -1 && mc.player.containerMenu == mc.player.inventoryMenu) {
               int hotbar = this.previousSelectedSlot >= 0 && this.previousSelectedSlot < 9
                  ? this.previousSelectedSlot
                  : mc.player.getInventory().getSelectedSlot();
               this.displacedStack = mc.player.getInventory().getItem(hotbar).copy();
               Click.skip = true;
               mc.gameMode.handleContainerInput(0, inventorySlot, hotbar, ContainerInput.SWAP, mc.player);
               this.swappedInventorySlot = inventorySlot;
               this.rocketHotbarSlot = hotbar;
               this.inventorySwapped = true;
               this.selectHotbarSlot(hotbar);
               return mc.player.getMainHandItem().is(Items.FIREWORK_ROCKET);
            } else {
               this.rocketHotbarSlot = -1;
               return false;
            }
         }
      }
   }

   public void selectHotbarSlot(int slot) {
      if (mc.player.getInventory().getSelectedSlot() != slot) {
         mc.player.getInventory().setSelectedSlot(slot);
      }

      mc.gameMode.ensureHasSentCarriedItem();
   }

   public void restoreHeldItem() {
      this.restoreInventorySwap();
      if (this.previousSelectedSlot >= 0 && this.previousSelectedSlot < 9) {
         this.selectHotbarSlot(this.previousSelectedSlot);
      }
   }

   public boolean restoreInventorySwap() {
      if (!this.inventorySwapped) {
         return true;
      }

      if (mc.player.containerMenu == mc.player.inventoryMenu && this.swappedInventorySlot >= 0 && this.rocketHotbarSlot >= 0) {
         ItemStack stored = mc.player.getInventory().getItem(this.swappedInventorySlot);
         boolean storedItemUnchanged = ItemStack.isSameItemSameComponents(stored, this.displacedStack) && stored.getCount() == this.displacedStack.getCount();
         ItemStack hotbar = mc.player.getInventory().getItem(this.rocketHotbarSlot);
         boolean hotbarSafe = hotbar.isEmpty() || hotbar.is(Items.FIREWORK_ROCKET);
         if (storedItemUnchanged && hotbarSafe) {
            Click.skip = true;
            mc.gameMode.handleContainerInput(0, this.swappedInventorySlot, this.rocketHotbarSlot, ContainerInput.SWAP, mc.player);
         }

         this.inventorySwapped = false;
         this.swappedInventorySlot = -1;
         this.displacedStack = ItemStack.EMPTY;
         this.rocketHotbarSlot = -1;
         return true;
      } else {
         return false;
      }
   }

   public double horizontalDistance() {
      return Math.hypot(this.targetX - mc.player.getX(), this.targetZ - mc.player.getZ());
   }

   public double horizontalSpeed() {
      Vec3 velocity = mc.player.getDeltaMovement();
      return Math.hypot(velocity.x, velocity.z);
   }

   public double groundClearance(double maxDistance) {
      int tick = mc.player.tickCount;
      if (this.cachedClearanceTick == tick) {
         return this.cachedClearance;
      }

      Vec3 from = mc.player.position().add(0.0, 0.2, 0.0);
      BlockHitResult hit = mc.level
         .clip(new ClipContext(from, from.subtract(0.0, maxDistance, 0.0), net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, mc.player));
      this.cachedClearance = hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
         ? Math.max(0.0, mc.player.getY() - hit.getLocation().y)
         : maxDistance;
      this.cachedClearanceTick = tick;
      return this.cachedClearance;
   }

   public double forwardObstacleDistance(double dx, double dz, double range) {
      double length = Math.hypot(dx, dz);
      if (!(length < 0.001) && !(range <= 0.0)) {
         Vec3 from = mc.player.getEyePosition();
         Vec3 to = from.add(dx / length * range, 0.0, dz / length * range);
         BlockHitResult hit = mc.level.clip(new ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, mc.player));
         return hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? from.distanceTo(hit.getLocation()) : Double.POSITIVE_INFINITY;
      } else {
         return Double.POSITIVE_INFINITY;
      }
   }

   public void stop(String message) {
      if (this.active) {
         if (mc.player != null && mc.gameMode != null) {
            this.restoreHeldItem();
         }

         this.clearState();
         RotationHandler rotationHandler = RotationHandler.getInstance();
         if (rotationHandler.currentPriority() == 90000) {
            rotationHandler.stopRotation();
         }

         CreatePrefixUtil.send(ChatFormatting.GRAY + message);
      }
   }

   public void clearState() {
      this.active = false;
      this.pendingRocket = false;
      this.pendingSprintReset = false;
      this.previousSelectedSlot = -1;
      this.rocketHotbarSlot = -1;
      this.swappedInventorySlot = -1;
      this.displacedStack = ItemStack.EMPTY;
      this.inventorySwapped = false;
      this.climbing = true;
      this.smoothPitch = 0.0F;
      this.cachedClearanceTick = Integer.MIN_VALUE;
   }

   public static String formatCoordinate(double value) {
      return value == Math.rint(value) ? Long.toString((long)value) : Double.toString(value);
   }
}
