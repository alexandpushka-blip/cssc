package tech.templar.base.event;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;

/** Fired after an input or sprint command passes cancellation and enters the network write queue. */
public final class PlayerInputSentEvent extends Event {
   public final Connection connection;
   public final Packet<?> packet;

   public PlayerInputSentEvent(Connection connection, Packet<?> packet) {
      this.connection = connection;
      this.packet = packet;
   }
}
