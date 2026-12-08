package tech.templar.network;
import tech.templar.base.event.Packet;
import tech.templar.render.BlurAware;
import tech.templar.util.combat.Action;

import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.protocol.game.ClientboundAwardStatsPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;

public final class PingUtil implements BlurAware {
   public static final long DEAD_MS = 3000L;
   public static final long PROBE_TIMEOUT_NS = 10000000000L;
   public static volatile long sentAt;
   public static volatile long lastPacket;
   public static volatile int measured = -1;
   public static volatile float jitterMs = -1.0F;
   public static int lastRtt = -1;
   public static long probedAt;

   public static int ping(long intervalMs) {
      if (isLocal()) {
         reset();
         return 0;
      } else {
         probe(Math.max(250L, intervalMs));
         if (offline()) {
            return -1;
         } else {
            return measured >= 0 ? measured : listLatency();
         }
      }
   }

   public static boolean offline() {
      return lastPacket != 0L && System.currentTimeMillis() - lastPacket > 3000L;
   }

   public static int jitter() {
      return !(jitterMs < 0.0F) && !offline() ? Math.round(jitterMs) : -1;
   }

   public static void record(net.minecraft.network.protocol.Packet<?> packet) {
      lastPacket = System.currentTimeMillis();
      if (sentAt != 0L && packet instanceof ClientboundAwardStatsPacket) {
         int rtt = (int)((System.nanoTime() - sentAt) / 1000000L);
         if (lastRtt >= 0) {
            int delta = Math.abs(rtt - lastRtt);
            jitterMs = jitterMs < 0.0F ? delta : jitterMs + (delta - jitterMs) * 0.25F;
         }

         lastRtt = rtt;
         measured = Math.max(0, rtt);
         sentAt = 0L;
      }
   }

   public static boolean isLocal() {
      return mc.player != null && mc.player.connection != null && mc.player.connection.getConnection().isMemoryConnection();
   }

   public static void probe(long intervalMs) {
      if (mc.player != null && mc.player.connection != null) {
         long pending = sentAt;
         if (pending != 0L) {
            if (System.nanoTime() - pending >= 10000000000L) {
               sentAt = 0L;
               measured = -1;
               jitterMs = -1.0F;
               lastRtt = -1;
               probedAt = System.currentTimeMillis();
            }
         } else {
            long now = System.currentTimeMillis();
            if (now - probedAt >= intervalMs) {
               probedAt = now;
               sentAt = System.nanoTime();
               mc.player
                  .connection
                  .send(new ServerboundClientCommandPacket(net.minecraft.network.protocol.game.ServerboundClientCommandPacket.Action.REQUEST_STATS));
            }
         }
      } else {
         reset();
      }
   }

   public static int listLatency() {
      if (mc.player != null && mc.player.connection != null) {
         PlayerInfo info = mc.player.connection.getPlayerInfo(mc.player.getUUID());
         return info == null ? 0 : Math.max(0, info.getLatency());
      } else {
         return 0;
      }
   }

   public static void reset() {
      sentAt = 0L;
      lastPacket = 0L;
      measured = -1;
      jitterMs = -1.0F;
      lastRtt = -1;
      probedAt = 0L;
   }
}
