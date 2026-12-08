package tech.templar.auth;

import java.io.IOException;

public final class AuthException extends IOException {
   public AuthException(String message) {
      super(message);
   }
}
