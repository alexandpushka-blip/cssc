package tech.templar.features.module.movement;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import tech.templar.base.mixins.ILivingEntityDataAccessor;
import tech.templar.base.module.Category;
import tech.templar.base.event.UpdateEvent;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.event.Event;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.network.SendPacketUtil;
import tech.templar.base.event.PacketDirection;

@ModuleInfo(name = "NoSlow", category = Category.Movement)
public class NoSlow extends Module {
   public final ColorMode mode = new ColorMode("Мод").values("Vanilla", "Grim").defaultValue("Grim");
   public final Object transactionLock = new Object();
   public final ArrayDeque<ServerboundPongPacket> heldTransactions = new ArrayDeque<>();
   public boolean waitingForPostMetadataTransaction;
   public boolean holdingTransactions;
   public int postMetadataTransactionId;
   public long holdStartedNanos;
   public long stoppedUsingAtNanos;
   public Object connectionToken;
   public volatile boolean desynced;

   @Override
   public void onEvent(Event event) {
      if (this.mode.is("Vanilla")) {
         this.resetItemSession(true);
      } else {
         if (event instanceof tech.templar.base.event.Packet packetEvent) {
            this.handlePacket(packetEvent);
         }

         if (event instanceof UpdateEvent) {
            if (mc.player == null) {
               this.stoppedUsingAtNanos = 0L;
               this.resetItemSession(true);
            } else if (!mc.player.isUsingItem()) {
               long now = System.nanoTime();
               if (this.stoppedUsingAtNanos == 0L) {
                  this.stoppedUsingAtNanos = now;
               }

               if (now - this.stoppedUsingAtNanos >= 100000000L) {
                  this.resetItemSession(true);
               }
            } else {
               this.stoppedUsingAtNanos = 0L;
               if (mc.player.isFallFlying() || this.isHoldExpired()) {
                  this.suspendCurrentUse();
               }
            }
         }
      }
   }

   public float modifyItemUseMultiplier(float original) {
      return this.canBypassItemSlowdown() ? 1.0F : (mc.player.getUseItemRemainingTicks() % 2 == 0 ? 1.0F : original);
   }

   public boolean shouldIgnoreItemSlowdown() {
      return this.canBypassItemSlowdown();
   }

   public boolean canBypassItemSlowdown() {
      return this.mode.is("Vanilla") || this.desynced && mc.player != null && mc.player.isUsingItem() && !mc.player.isFallFlying();
   }

   public boolean owns(Packet<?> packet) {
      return packet instanceof ServerboundPongPacket pong && this.isGrimTransaction(pong.getId());
   }

   public void handlePacket(tech.templar.base.event.Packet event) {
      Packet<?> packet = event.getPacket();
      if (event.getType() == PacketDirection.RECEIVE) {
         if (packet instanceof ClientboundDisconnectPacket || packet instanceof ClientboundLoginPacket) {
            this.resetItemSession(false);
         } else if (packet instanceof ClientboundRespawnPacket) {
            this.resetItemSession(true);
         } else {
            if (this.isMovementBarrier(packet)) {
               this.suspendCurrentUse();
            }

            if (packet instanceof ClientboundSetEntityDataPacket metadata) {
               Boolean activeUse = this.getUseMetadataState(metadata);
               if (activeUse != null) {
                  if (!activeUse) {
                     this.resetItemSession(true);
                  } else {
                     this.beginMetadataWindow();
                  }

                  return;
               }
            }

            if (packet instanceof ClientboundPingPacket ping) {
               this.beginHoldingAt(ping.getId());
            }
         }
      } else if (packet instanceof ServerboundPongPacket pong) {
         this.holdTransaction(event, pong);
      } else {
         if (this.isItemStateReset(packet)) {
            this.resetItemSession(true);
         }
      }
   }

   public Boolean getUseMetadataState(ClientboundSetEntityDataPacket packet) {
      if (mc.player != null && packet.id() == mc.player.getId()) {
         int useFlagsId = ILivingEntityDataAccessor.templar$getLivingEntityFlags().id();

         for (DataValue<?> value : packet.packedItems()) {
            if (value.id() == useFlagsId && value.value() instanceof Byte flags) {
               return (flags & 1) != 0;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public void beginMetadataWindow() {
      this.resetItemSession(true);
      synchronized (this.transactionLock) {
         this.waitingForPostMetadataTransaction = true;
         this.connectionToken = mc.getConnection();
      }
   }

   public void beginHoldingAt(int transactionId) {
      if (this.isGrimTransaction(transactionId)) {
         synchronized (this.transactionLock) {
            if (this.waitingForPostMetadataTransaction) {
               this.waitingForPostMetadataTransaction = false;
               this.holdingTransactions = true;
               this.postMetadataTransactionId = transactionId;
               this.connectionToken = mc.getConnection();
            }
         }
      }
   }

   public void holdTransaction(tech.templar.base.event.Packet event, ServerboundPongPacket pong) {
      if (this.isGrimTransaction(pong.getId())) {
         synchronized (this.transactionLock) {
            if (this.holdingTransactions) {
               if (this.desynced || pong.getId() == this.postMetadataTransactionId) {
                  this.heldTransactions.addLast(pong);
                  if (!this.desynced) {
                     this.desynced = true;
                     this.holdStartedNanos = System.nanoTime();
                  }

                  event.cancel();
               }
            }
         }
      }
   }

   public boolean isItemStateReset(Packet<?> packet) {
      if (packet instanceof ServerboundSetCarriedItemPacket) {
         return true;
      } else {
         return !(packet instanceof ServerboundUseItemOnPacket) && !(packet instanceof ServerboundUseItemPacket)
            ? packet instanceof ServerboundPlayerActionPacket action && action.getAction() == Action.RELEASE_USE_ITEM
            : true;
      }
   }

   public boolean isHoldExpired() {
      synchronized (this.transactionLock) {
         return this.desynced && System.nanoTime() - this.holdStartedNanos >= 2500000000L;
      }
   }

   public void suspendCurrentUse() {
      this.finishItemSession(true, true);
   }

   public void resetItemSession(boolean send) {
      this.finishItemSession(send, false);
   }

   public boolean isMovementBarrier(Packet<?> packet) {
      if (!(packet instanceof ClientboundSetEntityMotionPacket velocity)) {
         return packet instanceof ClientboundExplodePacket explosion
            ? explosion.playerKnockback().filter(knockback -> knockback.lengthSqr() > 0.0).isPresent()
            : packet instanceof ClientboundPlayerPositionPacket;
      } else {
         return mc.player != null && velocity.id() == mc.player.getId();
      }
   }

   public void finishItemSession(boolean send, boolean suspend) {
      List<ServerboundPongPacket> transactions;
      Object expectedConnection;
      synchronized (this.transactionLock) {
         boolean hasActiveSession = this.waitingForPostMetadataTransaction || this.holdingTransactions || this.desynced || !this.heldTransactions.isEmpty();
         if (suspend && !hasActiveSession) {
            return;
         }

         if (!hasActiveSession) {
            return;
         }

         this.waitingForPostMetadataTransaction = false;
         this.holdingTransactions = false;
         this.desynced = false;
         this.postMetadataTransactionId = 0;
         this.holdStartedNanos = 0L;
         expectedConnection = this.connectionToken;
         this.connectionToken = null;
         transactions = new ArrayList<>(this.heldTransactions);
         this.heldTransactions.clear();
      }

      if (send && mc.getConnection() != null && mc.getConnection() == expectedConnection) {
         for (ServerboundPongPacket transaction : transactions) {
            SendPacketUtil.sendSilentPacket(transaction);
         }
      }
   }

   public boolean isGrimTransaction(int id) {
      return true;
   }

   @Override
   public void onEnable() {
      this.resetItemSession(false);
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.resetItemSession(true);
      super.onDisable();
   }
}
