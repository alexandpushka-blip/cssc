package tech.templar.util.io;
import tech.templar.util.cache.Duplicate;
import tech.templar.util.system.Diagnostic;

import java.util.List;

public record ImportResult(List<Duplicate> entries, List<Diagnostic> diagnostics) {

   public ImportResult {
      entries = List.copyOf(entries);
      diagnostics = List.copyOf(diagnostics);
   }
}
