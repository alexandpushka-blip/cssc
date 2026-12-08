package tech.templar.features.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSource;
import tech.templar.util.player.PilotIntentHandler;
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;

@CommandInfo(name = "ai", help = "Умный помощник Baritone: .ai вскопай 2 стака обломков")
public class AiCommand extends CommandList {
   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.executes(ctx -> {
         PilotIntentHandler.INSTANCE.handle("");
         return 1;
      });
      builder.then(this.argument("phrase", StringArgumentType.greedyString()).executes(ctx -> {
         String phrase = StringArgumentType.getString(ctx, "phrase");
         PilotIntentHandler.INSTANCE.handle(phrase);
         return 1;
      }));
   }

   @Override
   public void handleClickEvent(String command) {
      if (command != null) {
         String c = command.trim();
         if (c.startsWith(".ai")) {
            String rest = c.length() > 3 ? c.substring(3).trim() : "";
            PilotIntentHandler.INSTANCE.handle(rest);
         }
      }
   }
}
