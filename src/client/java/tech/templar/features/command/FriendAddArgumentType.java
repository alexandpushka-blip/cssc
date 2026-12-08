package tech.templar.features.command;
import tech.templar.util.text.ClientText;
import tech.templar.render.BlurAware;
import tech.templar.util.text.SuggestMatchingUtil;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import tech.templar.Templar;

public class FriendAddArgumentType implements ArgumentType<String>, BlurAware {
   public static final SimpleCommandExceptionType ALREADY_FRIEND = new SimpleCommandExceptionType(ClientText.component("Этот игрок уже в списке друзей"));

   public String parse(StringReader reader) throws CommandSyntaxException {
      String name = reader.readUnquotedString();
      if (Templar.getInstance().getFriendManager().isFriend(name)) {
         throw ALREADY_FRIEND.createWithContext(reader);
      } else {
         return name;
      }
   }

   public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
      if (mc.getConnection() == null) {
         return Suggestions.empty();
      }

      String ownName = mc.getUser().getName();
      List<String> playerNames = new ArrayList<>();

      for (PlayerInfo player : mc.getConnection().getOnlinePlayers()) {
         String playerName = player.getProfile().name();
         if (!playerName.equals(ownName) && !Templar.getInstance().getFriendManager().isFriend(playerName)) {
            playerNames.add(playerName);
         }
      }

      return SuggestMatchingUtil.suggestMatching(builder, playerNames);
   }
}
