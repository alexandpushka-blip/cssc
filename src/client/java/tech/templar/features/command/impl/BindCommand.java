package tech.templar.features.command.impl;
import tech.templar.util.text.ClientText;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.RunCommand;
import net.minecraft.network.chat.HoverEvent.ShowText;
import tech.templar.Templar;
import tech.templar.base.setting.Bind;
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.util.render.GetKeyUtil;
import tech.templar.base.module.Module;
import tech.templar.features.command.BoundModuleArgumentType;
import tech.templar.features.command.KeyArgumentType;
import tech.templar.features.command.ModuleArgumentType;

@CommandInfo(name = "bind", help = "Привязывает модуль к определенной клавише")
public class BindCommand extends CommandList {
   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.then(
         this.literal("add")
            .then(
               this.literal("ClickGUI")
                  .then(
                     this.argument("key", new KeyArgumentType())
                        .executes(
                           context -> {
                              String key = ((String)context.getArgument("key", String.class)).toUpperCase();
                              Integer bindKey = GetKeyUtil.getKey(key);
                              if (bindKey == -1) {
                                 return 0;
                              }

                              CreatePrefixUtil.send(
                                 ChatFormatting.WHITE
                                    + "ClickGUI"
                                    + ChatFormatting.GRAY
                                    + ClientText.label(" теперь привязан к клавише ")
                                    + ChatFormatting.WHITE
                                     + GetKeyUtil.getKey(bindKey)
                              );
                              Templar.getInstance().getClickGui().getBind().setKey(bindKey);
                              return 1;
                           }
                        )
                  )
            )
            .then(
               this.argument("module", new ModuleArgumentType())
                  .then(
                     this.argument("key", new KeyArgumentType())
                        .executes(
                           context -> {
                              Module module = (Module)context.getArgument("module", Module.class);
                              String key = ((String)context.getArgument("key", String.class)).toUpperCase();
                              Integer bindKey = GetKeyUtil.getKey(key);
                              CreatePrefixUtil.send(
                                 ChatFormatting.GRAY
                                    + ClientText.label("Модуль ")
                                    + ChatFormatting.WHITE
                                    + module.getInfo().name()
                                    + ChatFormatting.GRAY
                                    + ClientText.label(" теперь привязан к клавише ")
                                    + ChatFormatting.WHITE
                                     + GetKeyUtil.getKey(bindKey)
                              );
                              module.getBind().setKey(bindKey);
                              return 1;
                           }
                        )
                  )
            )
      );
      builder.then(
         this.literal("remove")
            .then(
               this.literal("ClickGUI")
                  .executes(context -> {
                     this.removeClickGuiBind();
                     return 1;
                  })
            )
            .then(
               this.argument("module", new BoundModuleArgumentType())
                  .executes(
                     context -> {
                        Module module = (Module)context.getArgument("module", Module.class);
                        CreatePrefixUtil.send(
                           ChatFormatting.GRAY
                              + ClientText.label("Модуль ")
                              + ChatFormatting.WHITE
                              + module.getInfo().name()
                              + ChatFormatting.GRAY
                              + ClientText.label(" отвязан от клавиши ")
                              + ChatFormatting.WHITE
                               + tech.templar.util.render.GetKeyUtil.formatKeyName(module.getBind().stringKey())
                        );
                        module.getBind().setKey(-1);
                        return 1;
                     }
                  )
            )
      );
      builder.then(
         this.literal("list")
            .executes(
               context -> {
                  Bind clickGuiBind = Templar.getInstance().getClickGui().getBind();
                  if (!this.hasBoundModules() && clickGuiBind.getKey() == -1) {
                     CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список биндов пуст"));
                     return 0;
                  }

                  CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список биндов:"));

                  if (clickGuiBind.getKey() != -1) {
                     MutableComponent base = Component.literal(
                            ChatFormatting.WHITE + "ClickGUI" + ChatFormatting.GRAY + " → " + ChatFormatting.WHITE + tech.templar.util.render.GetKeyUtil.formatKeyName(clickGuiBind.stringKey()) + " "
                        )
                        .withStyle(ChatFormatting.GRAY);
                     MutableComponent remove = ClientText.component("[Удалить]")
                        .withStyle(ChatFormatting.RED)
                        .withStyle(
                           style -> style.withHoverEvent(new ShowText(ClientText.component("Разбиндить ClickGUI")))
                              .withClickEvent(new RunCommand(".bind remove ClickGUI"))
                        );
                     CreatePrefixUtil.send(base.append(remove));
                  }

                  for (Module module : Templar.getInstance().getModuleManager().getModules()) {
                     if (module.getBind().getKey() != -1) {
                        String moduleName = module.getInfo().name();
                         String keyName = tech.templar.util.render.GetKeyUtil.formatKeyName(module.getBind().stringKey());
                        MutableComponent base = Component.literal(
                              ChatFormatting.WHITE + moduleName + ChatFormatting.GRAY + " → " + ChatFormatting.WHITE + keyName + " "
                           )
                           .withStyle(ChatFormatting.GRAY);
                        MutableComponent remove = ClientText.component("[Удалить]")
                           .withStyle(ChatFormatting.RED)
                           .withStyle(
                              style -> style.withHoverEvent(new ShowText(ClientText.component("Разбиндить модуль")))
                                 .withClickEvent(new RunCommand(".bind remove " + moduleName))
                           );
                        CreatePrefixUtil.send(base.append(remove));
                     }
                  }

                  return 1;
               }
            )
      );
      builder.then(this.literal("clear").executes(context -> {
         if (!this.hasBoundModules()) {
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список биндов пуст"));
            return 0;
         }

         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список биндов очищен"));

         for (Module module : Templar.getInstance().getModuleManager().getModules()) {
            if (module.getBind().getKey() != -1) {
               module.getBind().setKey(-1);
            }
         }

         return 1;
      }));
   }

   public boolean hasBoundModules() {
      for (Module module : Templar.getInstance().getModuleManager().getModules()) {
         if (module.getBind().getKey() != -1) {
            return true;
         }
      }

      return false;
   }

   private void removeClickGuiBind() {
      Bind bind = Templar.getInstance().getClickGui().getBind();
      CreatePrefixUtil.send(
         ChatFormatting.WHITE
            + "ClickGUI"
            + ChatFormatting.GRAY
            + ClientText.label(" отвязан от клавиши ")
            + ChatFormatting.WHITE
             + tech.templar.util.render.GetKeyUtil.formatKeyName(bind.stringKey())
      );
      bind.setKey(-1);
   }

   @Override
   public void handleClickEvent(String command) {
      if (command.startsWith(".bind remove ")) {
         String moduleName = command.substring(".bind remove ".length()).trim();
         if (moduleName.equalsIgnoreCase("ClickGUI")) {
            this.removeClickGuiBind();
            return;
         }

         Module module = Templar.getInstance().getModuleManager().find(moduleName);
         if (module != null) {
            CreatePrefixUtil.send(
               ChatFormatting.GRAY
                  + ClientText.label("Модуль ")
                  + ChatFormatting.WHITE
                  + module.getInfo().name()
                  + ChatFormatting.GRAY
                  + ClientText.label(" отвязан от клавиши ")
                  + ChatFormatting.WHITE
                   + tech.templar.util.render.GetKeyUtil.formatKeyName(module.getBind().stringKey())
            );
            module.getBind().setKey(-1);
         }
      }
   }
}
