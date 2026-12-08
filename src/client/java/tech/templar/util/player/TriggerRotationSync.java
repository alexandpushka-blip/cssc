package tech.templar.util.player;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/** Last rotation actually queued on this connection, tracked even while Trigger Bot is disabled. */
public final class TriggerRotationSync {
   private volatile Rotation rotation;

   public record Rotation(Object connection, Object player, float yaw, float pitch) { }

   public synchronized void movementSent(Object connection, Object player, ServerboundMovePlayerPacket packet) {
      Rotation previous = this.rotation;
      if (previous != null && (previous.connection() != connection || previous.player() != player)) this.rotation = null;
      if (!packet.hasRotation()) return;
      float yaw = packet.getYRot(0.0F), pitch = packet.getXRot(0.0F);
      this.rotation = connection != null && player != null && Float.isFinite(yaw) && Float.isFinite(pitch)
         ? new Rotation(connection, player, yaw, Math.clamp(pitch, -90.0F, 90.0F)) : null;
   }

   public Rotation rotationFor(Object connection, Object player) {
      Rotation latest = this.rotation;
      return latest != null && latest.connection() == connection && latest.player() == player ? latest : null;
   }

   public synchronized void reset() {
      this.rotation = null;
   }
}
