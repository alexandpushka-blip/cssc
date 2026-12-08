package tech.templar.util.system;
import tech.templar.util.render.Severity;
import tech.templar.world.Path;

import java.util.Objects;

public record Diagnostic(Severity severity, String code, String message, java.nio.file.Path source) {

   public Diagnostic {
      severity = Objects.requireNonNull(severity, "severity");
      code = Objects.requireNonNull(code, "code").strip();
      message = Objects.requireNonNull(message, "message").strip();
      if (!code.isEmpty() && !message.isEmpty()) {
         if (source != null) {
            source = source.toAbsolutePath().normalize();
         }
      } else {
         throw new IllegalArgumentException("Diagnostic code and message are required");
      }
   }
}
