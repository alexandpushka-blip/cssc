package tech.templar.base.mixins;

import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Connection.class)
public interface IConnection {
   @Invoker("channelRead0")
   void templar$receivePacket(ChannelHandlerContext channelHandlerContext, Packet<?> packet);
}
