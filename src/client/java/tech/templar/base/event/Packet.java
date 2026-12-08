package tech.templar.base.event;

import lombok.Generated;
import net.minecraft.network.Connection;
import org.jetbrains.annotations.Nullable;

public class Packet extends Event {
   public final net.minecraft.network.protocol.Packet<?> packet;
   public final PacketDirection type;
   @Nullable
   public final Connection connection;

   @Generated
   public net.minecraft.network.protocol.Packet<?> getPacket() {
      return this.packet;
   }

   @Generated
   public PacketDirection getType() {
      return this.type;
   }

   @Nullable
   public Connection getConnection() {
      return this.connection;
   }

   @Generated
   public Packet(net.minecraft.network.protocol.Packet<?> packet, PacketDirection type) {
      this(packet, type, null);
   }

   public Packet(net.minecraft.network.protocol.Packet<?> packet, PacketDirection type, @Nullable Connection connection) {
      this.packet = packet;
      this.type = type;
      this.connection = connection;
   }
}
