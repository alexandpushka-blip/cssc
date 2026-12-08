package tech.templar.features.module.misc;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket.Action;
import tech.templar.base.event.Event;
import tech.templar.base.event.Packet;
import tech.templar.base.event.PacketDirection;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.network.SendPacketUtil;

@ModuleInfo(name = "RPSpoofer", category = Category.Misc)
public class RPSpoofer extends Module {
   @Override
   public void onEvent(Event event) {
      if (event instanceof Packet e && e.getType() == PacketDirection.RECEIVE
         && e.getPacket() instanceof ClientboundResourcePackPushPacket packet) {
         Connection connection = e.getConnection();
         if (connection != null) {
            SendPacketUtil.sendSilentPacket(connection, new ServerboundResourcePackPacket(packet.id(), Action.ACCEPTED));
            SendPacketUtil.sendSilentPacket(connection, new ServerboundResourcePackPacket(packet.id(), Action.DOWNLOADED));
            SendPacketUtil.sendSilentPacket(connection, new ServerboundResourcePackPacket(packet.id(), Action.SUCCESSFULLY_LOADED));
            e.cancel();
         }
      }
   }
}
