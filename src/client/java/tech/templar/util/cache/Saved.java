package tech.templar.util.cache;

import java.util.UUID;

public final class Saved {
   public final String clientId;
   public final String refreshToken;
   public final UUID uuid;

   public Saved(String clientId, String refreshToken, UUID uuid) {
      this.clientId = clientId;
      this.refreshToken = refreshToken;
      this.uuid = uuid;
   }

   @Override
   public String toString() {
      return "SavedAccount[redacted]";
   }
}
