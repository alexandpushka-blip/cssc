package tech.templar.features.command;
import tech.templar.render.BlurAware;
import tech.templar.util.text.SuggestMatchingUtil;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.multiplayer.PlayerInfo;

public class PlayerNameArgumentType implements ArgumentType<String>, BlurAware {
   public String parse(StringReader reader) throws CommandSyntaxException {
      return reader.readUnquotedString();
   }

   public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
      if (mc.getConnection() == null) {
         return Suggestions.empty();
      }

      String ownName = mc.getUser().getName();
      List<String> playerNames = new ArrayList<>();

      for (PlayerInfo player : mc.getConnection().getOnlinePlayers()) {
         String playerName = player.getProfile().name();
         if (!playerName.equals(ownName)) {
            playerNames.add(playerName);
         }
      }

      return SuggestMatchingUtil.suggestMatching(builder, playerNames);
   }
}
