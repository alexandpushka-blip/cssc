package tech.templar.features.command;
import tech.templar.base.module.Module;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;
import tech.templar.Templar;

public class BoundModuleArgumentType implements ArgumentType<Module> {
   public Module parse(StringReader stringReader) throws CommandSyntaxException {
      String moduleName = stringReader.readUnquotedString();

      for (Module module : Templar.getInstance().getModuleManager().getModules()) {
         if (moduleName.equalsIgnoreCase(module.getInfo().name()) && module.getBind().getKey() != -1) {
            return module;
         }
      }

      throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().create();
   }

   public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
      String remaining = builder.getRemaining().toLowerCase();

      for (Module module : Templar.getInstance().getModuleManager().getModules()) {
         if (module.getBind().getKey() != -1) {
            String name = module.getInfo().name();
            if (name.toLowerCase().startsWith(remaining)) {
               builder.suggest(name);
            }
         }
      }

      return builder.buildFuture();
   }
}
