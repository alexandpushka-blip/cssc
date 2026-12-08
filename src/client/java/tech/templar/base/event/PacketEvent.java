package tech.templar.base.event;

import lombok.Generated;

public class PacketEvent extends Event {
   public final net.minecraft.network.protocol.Packet<?> packet;
   public final PacketDirection type;

   @Generated
   public net.minecraft.network.protocol.Packet<?> getPacket() {
      return this.packet;
   }

   @Generated
   public PacketDirection getType() {
      return this.type;
   }

   @Generated
   public PacketEvent(net.minecraft.network.protocol.Packet<?> packet, PacketDirection type) {
      this.packet = packet;
      this.type = type;
   }
}
