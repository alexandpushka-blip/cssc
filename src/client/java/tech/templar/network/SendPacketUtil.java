package tech.templar.network;
import tech.templar.base.event.Packet;
import tech.templar.render.BlurAware;
import tech.templar.util.net.Previous;
import tech.templar.util.system.SendMode;

import io.netty.channel.ChannelFutureListener;
import lombok.Generated;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import org.jetbrains.annotations.Nullable;

public final class SendPacketUtil implements BlurAware {
   public static final ThreadLocal<Previous> sendContext = new ThreadLocal<>();
   public static final ThreadLocal<Previous> freeContexts = new ThreadLocal<>();

   public static void sendPacket(net.minecraft.network.protocol.Packet<?> packet) {
      ClientPacketListener connection = mc.getConnection();
      if (connection != null) {
         connection.send(packet);
      }
   }

   public static void sendSilentPacket(net.minecraft.network.protocol.Packet<?> packet) {
      ClientPacketListener connection = mc.getConnection();
      if (connection != null) {
         sendSilentPacket(connection.getConnection(), packet);
      }
   }

   public static void sendSilentPacket(Connection connection, net.minecraft.network.protocol.Packet<?> packet) {
      Previous context = pushContext(packet, SendMode.SILENT);

      try {
         connection.send(packet);
      } finally {
         popContext(context);
      }
   }

   public static void replayBlinkPacket(
      Connection connection, net.minecraft.network.protocol.Packet<?> packet, @Nullable ChannelFutureListener listener, boolean flush
   ) {
      Previous context = pushContext(packet, SendMode.REPLAY);

      try {
         connection.send(packet, listener, flush);
      } finally {
         popContext(context);
      }
   }

   public static SendMode beginSend(net.minecraft.network.protocol.Packet<?> packet) {
      Previous context = sendContext.get();
      if (context != null && context.packet == packet && !context.eventPhaseClaimed) {
         context.eventPhaseClaimed = true;
         if (context.mode == SendMode.SILENT) {
            restore(context.previous);
         }

         return context.mode;
      } else {
         return SendMode.NORMAL;
      }
   }

   public static boolean consumeBlinkReplay(net.minecraft.network.protocol.Packet<?> packet) {
      Previous context = sendContext.get();
      if (context != null && context.packet == packet && context.mode == SendMode.REPLAY && context.eventPhaseClaimed) {
         restore(context.previous);
         return true;
      } else {
         return false;
      }
   }

   public static Previous pushContext(net.minecraft.network.protocol.Packet<?> packet, SendMode mode) {
      Previous previous = sendContext.get();
      Previous context = freeContexts.get();
      if (context == null) {
         context = new Previous();
      } else {
         freeContexts.set(context.nextFree);
         context.nextFree = null;
      }

      context.packet = packet;
      context.mode = mode;
      context.previous = previous;
      context.eventPhaseClaimed = false;
      sendContext.set(context);
      return context;
   }

   public static void popContext(Previous context) {
      if (sendContext.get() == context) {
         restore(context.previous);
      }

      context.packet = null;
      context.mode = null;
      context.previous = null;
      context.eventPhaseClaimed = false;
      context.nextFree = freeContexts.get();
      freeContexts.set(context);
   }

   public static void restore(@Nullable Previous previous) {
      if (previous == null) {
         sendContext.remove();
      } else {
         sendContext.set(previous);
      }
   }

   @Generated
   public SendPacketUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
