package tech.templar.features.command.impl;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSource;
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;
import tech.templar.base.module.Module;
import tech.templar.features.command.ModuleArgumentType;

@CommandInfo(name = "toggle", help = "Переключает состояние активности модуля")
public class ToggleCommand extends CommandList {
   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.then(this.argument("modules", new ModuleArgumentType()).executes(context -> {
         Module module = (Module)context.getArgument("modules", Module.class);
         module.setEnabled(!module.isEnabled());
         return 1;
      }));
   }
}
