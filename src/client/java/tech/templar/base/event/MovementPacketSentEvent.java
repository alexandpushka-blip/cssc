package tech.templar.base.event;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/** Notification after movement passes send filters and is queued, not an acknowledgement from the server. */
public final class MovementPacketSentEvent extends Event {
   public final Connection connection;
   public final ServerboundMovePlayerPacket packet;

   public MovementPacketSentEvent(Connection connection, ServerboundMovePlayerPacket packet) {
      this.connection = connection;
      this.packet = packet;
   }
}
