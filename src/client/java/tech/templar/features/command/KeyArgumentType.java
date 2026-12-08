package tech.templar.features.command;
import tech.templar.util.render.GetKeyUtil;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;

public class KeyArgumentType implements ArgumentType<String> {
   public String parse(StringReader stringReader) throws CommandSyntaxException {
      String keyName = stringReader.readUnquotedString();

      for (String key : GetKeyUtil.keyMap.keySet()) {
         if (keyName.equalsIgnoreCase(key)) {
            return key;
         }
      }

      throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().create();
   }

   public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
      String remaining = builder.getRemaining().toLowerCase();
      GetKeyUtil.keyMap.keySet().forEach(key -> {
         if (key.toLowerCase().startsWith(remaining)) {
            builder.suggest(key);
         }
      });
      return builder.buildFuture();
   }
}
