package tech.templar.auth;

import java.util.UUID;

public final class Account {
   public final String name;
   public final String accessToken;
   public final String refreshToken;
   public final String clientId;
   public final UUID uuid;
   public final long expiresAt;

   public Account(String name, UUID uuid, String accessToken, String refreshToken, String clientId, long expiresAt) {
      this.name = name;
      this.uuid = uuid;
      this.accessToken = accessToken;
      this.refreshToken = refreshToken;
      this.clientId = clientId;
      this.expiresAt = expiresAt;
   }

   @Override
   public String toString() {
      return "MicrosoftAccount[redacted]";
   }
}
