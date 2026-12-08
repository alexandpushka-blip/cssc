package tech.templar.features.module.movement;

import java.util.List;
import java.util.Objects;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.util.system.TaskScheduler;
import tech.templar.base.module.Category;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.PostMotionEvent;
import tech.templar.base.event.Event;
import tech.templar.base.event.EntityMoveRelativeEvent;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.event.PacketEvent;
import tech.templar.util.math.PositionDelta;
import tech.templar.network.SendPacketUtil;
import tech.templar.world.Simulated;
import tech.templar.util.net.Sprint;
import tech.templar.util.player.SwapItem;
import tech.templar.util.world.BasicThrowUtil;
import tech.templar.util.system.TimeTask;
import tech.templar.base.event.Travel;
import tech.templar.base.event.PacketDirection;

@ModuleInfo(name = "AirStuck", category = Category.Movement)
public class AirStuck extends Module {
   public final Glow falling = new Glow("Только при падении").defaultValue(true);
   public final Glow swapToChestplate = new Glow("Свап на нагрудник").defaultValue(false);
   public final Glow swapToElytra = new Glow("Свапать обратно").defaultValue(false);
   public final Glow rotation = new Glow("Обход ротации").defaultValue(false);
   public boolean fall;
   public Vec3 vec3d;
   public Packet<?> lastPacket;
   public int ticksActive;
   public boolean releasePending;
   public boolean sentMovementThisTick;
   public boolean interceptedMovement;
   public final tech.templar.util.render.Timer REALLYWORLD_EBANNOE_GOVNO = new tech.templar.util.render.Timer();
   public boolean xz;

   @Override
   public void onEnable() {
      super.onEnable();
      if (this.releasePending) {
         this.releasePending = false;
      } else {
         this.fall = false;
         this.vec3d = null;
         this.lastPacket = null;
         this.ticksActive = 0;
         this.releasePending = false;
         this.sentMovementThisTick = false;
         this.interceptedMovement = false;
      }
   }

   private void equipFromInventory(int slot) {
      if (slot != -1 && mc.gameMode != null) {
         mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, slot, 0, ContainerInput.QUICK_MOVE, mc.player);
      }
   }

   @Override
   public void onDisable() {
      if (mc.player == null) {
         this.finishDisable();
      } else {
         if (this.swapToElytra.getValue()) {
            TaskScheduler.addTimeTask(new TimeTask(() -> 0, () -> {
               this.equipFromInventory(BasicThrowUtil.findBestElytraSlot());
               this.xz = false;
            }, () -> !this.isEnabled()));
         } else {
            this.xz = false;
         }

         if (!this.interceptedMovement && (!this.fall || this.ticksActive <= 1)) {
            this.finishDisable();
         } else {
            this.releasePending = true;
         }
      }
   }

   @Override
   public void onEvent(Event event) {
      if (mc.player == null) {
         if (this.releasePending) {
            this.finishDisable();
         }
      } else {
         if (event instanceof PostMotionEvent && this.fall) {
            this.ticksActive++;
         }

         if (event instanceof PacketEvent e && e.getType() == PacketDirection.SEND && e.getPacket() instanceof ServerboundMovePlayerPacket && !e.isCancelled()) {
            this.sentMovementThisTick = true;
         }

         if (event instanceof tech.templar.base.event.Packet e && e.getType() == PacketDirection.SEND && e.getPacket() instanceof ServerboundClientTickEndPacket) {
            if (this.releasePending && !this.sentMovementThisTick) {
               SendPacketUtil.sendSilentPacket(
                  Objects.requireNonNullElseGet(
                     this.lastPacket,
                     () -> new Rot(
                        mc.player.getYRot() + PositionDelta.random(-0.1F, 0.1F), mc.player.getXRot(), mc.player.onGround(), mc.player.horizontalCollision
                     )
                  )
               );
               this.finishDisable();
               return;
            }

            this.sentMovementThisTick = false;
         }

         if (event instanceof TickEvent) {
            if (!this.fall) {
               if (this.falling.getValue()) {
                  this.fall = (
                        (mc.level.getBlockState(mc.player.blockPosition().above(-2)).is(Blocks.WATER) ? pc.LastMotY <= -0.08 : pc.LastMotY <= -0.25)
                           || mc.player.isFallFlying()
                     )
                     && !pc.sprinting
                     && pc.sprintingChangeTicks > 0;
               } else {
                  this.fall = !pc.sprinting && pc.sprintingChangeTicks > 0;
               }

               this.vec3d = mc.player.getDeltaMovement();
            }

            if (this.fall
               && this.swapToChestplate.getValue()
               && mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA
               && !this.xz
               && this.REALLYWORLD_EBANNOE_GOVNO.isReached(600L)) {
               this.equipFromInventory(
                  BasicThrowUtil.find(
                     List.of(
                        Items.LEATHER_CHESTPLATE,
                        Items.CHAINMAIL_CHESTPLATE,
                        Items.IRON_CHESTPLATE,
                        Items.GOLDEN_CHESTPLATE,
                        Items.DIAMOND_CHESTPLATE,
                        Items.NETHERITE_CHESTPLATE
                     )
                  )
               );
               this.xz = true;
               this.REALLYWORLD_EBANNOE_GOVNO.reset();
            }
         }

         if (event instanceof Sprint e) {
            boolean condition = true;
            if (this.falling.getValue()) {
               if (Simulated.simulateLocalPlayer(1).fallDistance > 0.0F) {
                  condition = false;
               }
            } else {
               condition = false;
            }

            if (!condition) {
               e.setSprinting(false);
            }
         }

         if (this.fall) {
            if (event instanceof tech.templar.base.event.Packet e && e.getPacket() instanceof ServerboundMovePlayerPacket p && !pc.flag) {
               this.interceptedMovement = true;
               if (p instanceof Rot look) {
                  if (this.rotation.getValue()) {
                     SendPacketUtil.sendSilentPacket(
                        new PosRot(
                           mc.player.getX(),
                           mc.player.getY(),
                           mc.player.getZ(),
                           mc.player.getYRot(),
                           mc.player.getXRot(),
                           (int)this.vec3d.y == this.vec3d.y + 0.0784000015258789,
                           false
                        )
                     );
                  }

                  this.lastPacket = look;
               }

               e.cancel();
            }

            if (event instanceof EntityMoveRelativeEvent e && e.getEntity() == mc.player) {
               mc.player.setDeltaMovement(Vec3.ZERO);
            }

            if (event instanceof Travel e) {
               e.setOldVelocity(new Vec3(0.0, 0.0, 0.0));
            }
         }
      }
   }

   public void finishDisable() {
      if (this.fall && mc.player != null && this.vec3d != null) {
         mc.player.setDeltaMovement(this.vec3d);
      }

      this.vec3d = null;
      this.fall = false;
      this.lastPacket = null;
      this.releasePending = false;
      this.sentMovementThisTick = false;
      this.interceptedMovement = false;
      super.onDisable();
   }
}
