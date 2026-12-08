package tech.templar.features.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public class BlockArgumentType implements ArgumentType<String> {
   public String parse(StringReader reader) throws CommandSyntaxException {
      return reader.readUnquotedString();
   }

   public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
      String remaining = builder.getRemaining().toLowerCase();

      for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
         String suggestion = id.getNamespace().equals("minecraft") ? id.getPath() : id.toString();
         if (suggestion.toLowerCase().startsWith(remaining)) {
            builder.suggest(suggestion);
         }
      }

      return builder.buildFuture();
   }
}
