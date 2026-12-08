package tech.templar.features.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

public class MessageArgumentType implements ArgumentType<String> {
   public String parse(StringReader stringReader) throws CommandSyntaxException {
      StringBuilder line = new StringBuilder();

      while (stringReader.canRead()) {
         line.append(stringReader.read());
      }

      return line.toString();
   }
}
