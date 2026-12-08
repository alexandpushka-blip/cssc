package tech.templar.util.net;
import tech.templar.base.event.Packet;

public record Receive(net.minecraft.network.protocol.Packet<?> packet, long receivedAtNanos, long generation, boolean delayed) {
}
