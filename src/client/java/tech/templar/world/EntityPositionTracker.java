package tech.templar.world;
import tech.templar.base.event.Packet;
import tech.templar.base.event.PacketDirection;
import tech.templar.util.world.Pending;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;

public final class EntityPositionTracker {
   public static final long PENDING_TIMEOUT_MS = 2000L;
   public static final Map<Integer, Pending> BY_SEQUENCE = new ConcurrentHashMap<>();
   public static final Map<BlockPos, Pending> BY_POSITION = new ConcurrentHashMap<>();

   public static void capture(Packet event, Player player) {
      if (event != null) {
         cleanup();
         if (event.getType() == PacketDirection.SEND
            && event.getPacket() instanceof ServerboundUseItemOnPacket packet
            && player != null
            && player.getItemInHand(packet.getHand()).getItem() instanceof BlockItem) {
            BlockPos placed = packet.getHitResult().getBlockPos().relative(packet.getHitResult().getDirection()).immutable();
            Pending pending = new Pending(packet.getSequence(), placed, System.currentTimeMillis());
            Pending previous = BY_POSITION.put(placed, pending);
            if (previous != null) {
               BY_SEQUENCE.remove(previous.sequence(), previous);
            }

            BY_SEQUENCE.put(packet.getSequence(), pending);
         } else if (event.getType() == PacketDirection.RECEIVE) {
            if (event.getPacket() instanceof ClientboundBlockChangedAckPacket ack) {
               Pending pending = BY_SEQUENCE.get(ack.sequence());
               if (pending != null) {
                  pending.acknowledged = true;
               }
            } else if (event.getPacket() instanceof ClientboundBlockUpdatePacket update) {
               resolve(update.getPos());
            } else if (event.getPacket() instanceof ClientboundSectionBlocksUpdatePacket updates) {
               updates.runUpdates((pos, state) -> resolve(pos));
            }
         }
      }
   }

   public static boolean isConfirmed(BlockPos pos) {
      if (pos == null) {
         return false;
      } else {
         Pending pending = BY_POSITION.get(pos);
         if (pending == null) {
            return true;
         } else if (pending.acknowledged) {
            remove(pending);
            return true;
         } else if (System.currentTimeMillis() - pending.sentAt() > 2000L) {
            remove(pending);
            return true;
         } else {
            return false;
         }
      }
   }

   public static void resolve(BlockPos pos) {
      Pending pending = BY_POSITION.remove(pos);
      if (pending != null) {
         BY_SEQUENCE.remove(pending.sequence(), pending);
      }
   }

   public static void cleanup() {
      long cutoff = System.currentTimeMillis() - 2000L;
      BY_SEQUENCE.values().removeIf(pending -> {
         if (pending.sentAt() >= cutoff) {
            return false;
         }

         BY_POSITION.remove(pending.position(), pending);
         return true;
      });
   }

   public static void remove(Pending pending) {
      BY_SEQUENCE.remove(pending.sequence(), pending);
      BY_POSITION.remove(pending.position(), pending);
   }
}
