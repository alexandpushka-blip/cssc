package tech.templar.base.mixins;

import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.Templar;
import tech.templar.base.event.PacketEvent;
import tech.templar.base.event.MovementPacketSentEvent;
import tech.templar.base.event.PlayerInputSentEvent;
import tech.templar.network.PingUtil;
import tech.templar.base.event.EventBus;
import tech.templar.network.SendPacketUtil;
import tech.templar.util.system.SendMode;
import tech.templar.base.event.PacketDirection;

@Mixin(Connection.class)
public class ConnectionMixin {
   @Shadow
   private Channel channel;

   @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"), cancellable = true)
   private void onSendPacket(Packet<?> packet, @Nullable ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
      if (this.templar$isClientConnection()) {
         SendMode mode = SendPacketUtil.beginSend(packet);
         if (mode != SendMode.REPLAY) {
            boolean canceled = false;
            if (mode == SendMode.NORMAL) {
               tech.templar.base.event.Packet event = new tech.templar.base.event.Packet(packet, PacketDirection.SEND);
               EventBus.post(event);
               if (event.isCancelled()) {
                  canceled = true;
               }
            }

            PacketEvent event2 = new PacketEvent(packet, PacketDirection.SEND);
            if (canceled) {
               event2.cancelled = true;
            }

            EventBus.post(event2);
            if (canceled || event2.isCancelled()) {
               ci.cancel();
            }
         }
      }
   }

   @Inject(method = "sendPacket(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("TAIL"))
   private void templar$movementQueued(Packet<?> packet, @Nullable ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
      // sendPacket is reached only after send's cancellable handlers and queues its write before returning.
      if (!this.templar$isClientConnection()) return;
      if (packet instanceof ServerboundMovePlayerPacket movement) {
         EventBus.post(new MovementPacketSentEvent((Connection)(Object)this, movement));
      }
      if (packet instanceof ServerboundPlayerInputPacket || packet instanceof ServerboundPlayerCommandPacket) {
         EventBus.post(new PlayerInputSentEvent((Connection)(Object)this, packet));
      }
   }

   @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
   private void onReceivePacket(ChannelHandlerContext ctx, Packet<?> packet, CallbackInfo ci) {
      if (this.templar$isClientConnection()) {
         PingUtil.record(packet);
         tech.templar.base.event.Packet event = new tech.templar.base.event.Packet(packet, PacketDirection.RECEIVE, (Connection)(Object)this);
         EventBus.post(event);
         if (event.isCancelled()) {
            ci.cancel();
         }
      }
   }

   @Unique
   private boolean templar$isClientConnection() {
      return ((Connection)(Object)this).getReceiving() == PacketFlow.CLIENTBOUND;
   }

}
