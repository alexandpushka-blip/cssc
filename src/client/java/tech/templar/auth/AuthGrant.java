package tech.templar.auth;

public final class AuthGrant {
   public final String code;
   public final String verifier;

   public AuthGrant(String code, String verifier) {
      this.code = code;
      this.verifier = verifier;
   }

   @Override
   public String toString() {
      return "CookieAuthorizationGrant[redacted]";
   }
}
