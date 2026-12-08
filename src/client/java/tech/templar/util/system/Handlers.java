package tech.templar.util.system;
import tech.templar.util.player.JoinGame;
import tech.templar.util.player.JoinRequest;
import tech.templar.util.player.SpectateGame;

import com.sun.jna.Structure;
import java.util.List;

public final class Handlers extends Structure {
   public Ready ready;
   public Disconnected disconnected;
   public Errored errored;
   public JoinGame joinGame;
   public SpectateGame spectateGame;
   public JoinRequest joinRequest;

   public List<String> getFieldOrder() {
      return List.of("ready", "disconnected", "errored", "joinGame", "spectateGame", "joinRequest");
   }
}
