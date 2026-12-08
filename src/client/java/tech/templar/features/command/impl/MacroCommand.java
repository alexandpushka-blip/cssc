package tech.templar.features.command.impl;
import tech.templar.util.text.ClientText;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.RunCommand;
import net.minecraft.network.chat.HoverEvent.ShowText;
import tech.templar.Templar;
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.util.render.GetKeyUtil;
import tech.templar.util.script.Macro;
import tech.templar.features.command.MacroArgumentType;
import tech.templar.features.command.KeyArgumentType;

@CommandInfo(name = "macro", help = "Отправляет сообщение по бинду")
public class MacroCommand extends CommandList {
   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.then(
         this.literal("add")
            .then(
               this.argument("name", StringArgumentType.word())
                  .then(
                     this.argument("key", new KeyArgumentType())
                        .then(
                           this.argument("message", StringArgumentType.greedyString())
                              .executes(
                                 context -> {
                                    String name = (String)context.getArgument("name", String.class);
                                    String key = ((String)context.getArgument("key", String.class)).toUpperCase();
                                    String message = (String)context.getArgument("message", String.class);
                                    Integer bindKey = GetKeyUtil.getKey(key);
                                    Templar.getInstance().getMacroManager().addMacro(name, message, bindKey);
                                    CreatePrefixUtil.send(
                                       ChatFormatting.GRAY
                                          + ClientText.label("Создан макрос с именем ")
                                          + ChatFormatting.WHITE
                                          + name
                                          + ChatFormatting.GRAY
                                          + ClientText.label(" клавишей ")
                                          + ChatFormatting.WHITE
                                          + key
                                          + ChatFormatting.GRAY
                                          + ClientText.label(" и текстом ")
                                          + ChatFormatting.WHITE
                                          + message
                                    );
                                    return 1;
                                 }
                              )
                        )
                  )
            )
      );
      builder.then(this.literal("remove").then(this.argument("name", new MacroArgumentType()).executes(context -> {
         String name = (String)context.getArgument("name", String.class);
         Templar.getInstance().getMacroManager().removeMacro(name);
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Макрос с именем ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" удален"));
         return 1;
      })));
      builder.then(
         this.literal("list")
            .executes(
               context -> {
                  if (Templar.getInstance().getMacroManager().getMacros().isEmpty()) {
                     CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список макросов пуст"));
                     return 0;
                  }

                  CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список макросов:"));

                  for (Macro macro : Templar.getInstance().getMacroManager().getMacros()) {
                     String name = macro.getName();
                     String key = macro.getKeyName();
                     String message = macro.getMessage();
                     String displayMessage = message.length() > 30 ? message.substring(0, 27) + "..." : message;
                     MutableComponent base = Component.literal(
                           ChatFormatting.WHITE
                              + name
                              + ChatFormatting.GRAY
                              + " → "
                              + ChatFormatting.WHITE
                              + displayMessage
                              + ChatFormatting.GRAY
                              + " → "
                              + ChatFormatting.WHITE
                              + key
                              + ChatFormatting.GRAY
                              + " "
                        )
                        .withStyle(ChatFormatting.GRAY);
                     MutableComponent remove = ClientText.component("[Удалить]")
                        .withStyle(ChatFormatting.RED)
                        .withStyle(
                           style -> style.withHoverEvent(new ShowText(ClientText.component("Удалить макрос")))
                              .withClickEvent(new RunCommand(".macro remove " + name))
                        );
                     CreatePrefixUtil.send(base.append(remove));
                  }

                  return 1;
               }
            )
      );
      builder.then(this.literal("clear").executes(context -> {
         if (Templar.getInstance().getMacroManager().getMacros().isEmpty()) {
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список макросов пуст"));
            return 0;
         } else {
            Templar.getInstance().getMacroManager().clearMacros();
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список макросов очищен"));
            return 1;
         }
      }));
   }

   @Override
   public void handleClickEvent(String command) {
      if (command.startsWith(".macro remove ")) {
         String name = command.substring(".macro remove ".length()).trim();
         if (Templar.getInstance().getMacroManager().removeMacro(name)) {
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Макрос ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" удален"));
         }
      }
   }
}
