package tech.templar.util.text;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public final class SuggestMatchingUtil {
   public static CompletableFuture<Suggestions> suggestMatching(SuggestionsBuilder builder, Iterable<String> candidates) {
      String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);

      for (String candidate : candidates) {
         if (candidate != null && candidate.toLowerCase(Locale.ROOT).startsWith(remaining)) {
            builder.suggest(candidate);
         }
      }

      return builder.buildFuture();
   }
}
