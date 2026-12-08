package tech.templar.features.command.impl;
import tech.templar.util.text.ClientText;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSource;
import tech.templar.Templar;
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;
import tech.templar.util.render.CreatePrefixUtil;

@CommandInfo(name = "help", help = "пр")
public class HelpCommand extends CommandList {
   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.executes(context -> {
         for (CommandList command : Templar.getInstance().getCommandManager().getCommandList()) {
            if (!(command instanceof HelpCommand)) {
               CreatePrefixUtil.send(command.getHeader().name() + " - " + ClientText.label(command.getHeader().help()));
            }
         }

         return 1;
      });
   }
}
