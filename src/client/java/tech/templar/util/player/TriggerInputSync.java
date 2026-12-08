package tech.templar.util.player;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.entity.player.Input;

/** Input/sprint state accepted by the client's send queue, scoped to one connection and player. */
public final class TriggerInputSync {
   private Object connection;
   private Object player;
   private Input input;
   private boolean sprinting;

   public synchronized void sent(Object connection, Object player, Packet<?> packet) {
      if (connection == null || player == null) return;
      if (this.connection != connection || this.player != player) {
         this.connection = connection;
         this.player = player;
         this.input = null;
         this.sprinting = false;
      }
      if (packet instanceof ServerboundPlayerInputPacket update) this.input = update.input();
      if (packet instanceof ServerboundPlayerCommandPacket command) {
         switch (command.getAction()) {
            case START_SPRINTING -> this.sprinting = true;
            case STOP_SPRINTING -> this.sprinting = false;
            default -> { }
         }
      }
   }

   public synchronized boolean released(Object connection, Object player) {
      return this.connection == connection && this.player == player && this.input != null
         && !this.input.forward() && !this.input.sprint() && !this.sprinting;
   }

   public synchronized boolean sameInput(Object connection, Object player, Input input) {
      return this.connection == connection && this.player == player && input.equals(this.input);
   }

   public synchronized boolean sprinting(Object connection, Object player) {
      return this.connection == connection && this.player == player && this.sprinting;
   }

   public static Input serverInput(Input client, boolean releasing) {
      return releasing ? new Input(false, client.backward(), client.left(), client.right(),
         client.jump(), client.shift(), false) : client;
   }

   public synchronized void reset() {
      this.connection = null;
      this.player = null;
      this.input = null;
      this.sprinting = false;
   }
}
