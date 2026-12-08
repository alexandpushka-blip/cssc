package tech.templar.features.command;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import lombok.Generated;
import net.minecraft.commands.CommandSource;

public abstract class CommandList {
   public final int SINGLE_SUCCESS = 1;
   public final CommandInfo header = this.getClass().getAnnotation(CommandInfo.class);

   public abstract void build(LiteralArgumentBuilder<CommandSource> literalArgumentBuilder);

   public void handleClickEvent(String command) {
   }

   public LiteralArgumentBuilder<CommandSource> literal(String literal) {
      return LiteralArgumentBuilder.literal(literal);
   }

   public <T> RequiredArgumentBuilder<CommandSource, T> argument(String name, ArgumentType<T> type) {
      return RequiredArgumentBuilder.argument(name, type);
   }

   @Generated
   public CommandInfo getHeader() {
      return this.header;
   }
}
