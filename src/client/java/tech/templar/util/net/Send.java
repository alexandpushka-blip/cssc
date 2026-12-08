package tech.templar.util.net;
import tech.templar.base.event.Packet;

import io.netty.channel.ChannelFutureListener;
import org.jetbrains.annotations.Nullable;

public record Send(
   net.minecraft.network.protocol.Packet<?> packet,
   @Nullable ChannelFutureListener listener,
   boolean flush,
   long generation,
   boolean delayed,
   long queuedAtNanos
) {
}
