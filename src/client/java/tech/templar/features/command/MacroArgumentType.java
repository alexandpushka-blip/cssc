package tech.templar.features.command;
import tech.templar.util.script.Macro;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;
import tech.templar.Templar;

public class MacroArgumentType implements ArgumentType<String> {
   public String parse(StringReader stringReader) throws CommandSyntaxException {
      String moduleName = stringReader.readUnquotedString();

      for (Macro macro : Templar.getInstance().getMacroManager().getMacros()) {
         if (moduleName.equalsIgnoreCase(macro.getName())) {
            return macro.getName();
         }
      }

      throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().create();
   }

   public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
      String remaining = builder.getRemaining().toLowerCase();
      Templar.getInstance().getMacroManager().getMacros().forEach(module -> {
         String name = module.getName();
         if (name.toLowerCase().startsWith(remaining)) {
            builder.suggest(name);
         }
      });
      return builder.buildFuture();
   }
}
