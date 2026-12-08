package tech.templar.util.net;
import tech.templar.base.event.Packet;

import net.minecraft.network.protocol.game.ClientboundSetTimePacket;

public final class OnReceiveUtil {
   public static long lastGameTime = -1L;
   public static long lastWall;
   public static volatile double tps = 20.0;

   public static void onReceive(net.minecraft.network.protocol.Packet<?> packet) {
      if (packet instanceof ClientboundSetTimePacket time) {
         long now = System.currentTimeMillis();
         long gameTime = time.gameTime();
         if (lastGameTime >= 0L && lastWall != 0L && gameTime > lastGameTime) {
            double seconds = (now - lastWall) / 1000.0;
            long ticks = gameTime - lastGameTime;
            if (seconds > 0.05) {
               double instant = Math.min(20.0, ticks / seconds);
               tps = tps <= 0.0 ? instant : tps * 0.6 + instant * 0.4;
            }
         }

         lastGameTime = gameTime;
         lastWall = now;
      }
   }

   public static double getTps() {
      return Math.max(0.0, Math.min(20.0, tps));
   }
}
