package tech.templar.features.command.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.RunCommand;
import net.minecraft.network.chat.HoverEvent.ShowText;
import tech.templar.Templar;
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;
import tech.templar.config.Config;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.util.text.ClientText;
import tech.templar.util.text.SuggestMatchingUtil;

@CommandInfo(name = "cfg", help = "Управление конфигами")
public class CfgCommand extends CommandList {
   public List<Config> getConfigs() {
      return Templar.getInstance().getConfigManager().getConfigs();
   }

   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.then(this.literal("reset").executes(ctx -> {
         Templar.getInstance().getConfigManager().reset();
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Готово"));
         return 1;
      }));
      builder.then(this.literal("save").then(this.argument("name", StringArgumentType.word()).executes(ctx -> {
         String name = (String)ctx.getArgument("name", String.class);
         Templar.getInstance().getConfigManager().save(name);
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Конфиг ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" сохранен"));
         return 1;
      })));
      builder.then(
         this.literal("load")
            .then(
               this.argument("name", StringArgumentType.word())
                  .suggests((ctx, builder1) -> SuggestMatchingUtil.suggestMatching(builder1, this.getConfigs().stream().map(Config::name).toList()))
                  .executes(ctx -> {
                     String name = (String)ctx.getArgument("name", String.class);
                     this.loadConfig(name);
                     return 1;
                  })
            )
      );
      builder.then(
         this.literal("delete")
            .then(
               this.argument("name", StringArgumentType.word())
                  .suggests((ctx, builder1) -> SuggestMatchingUtil.suggestMatching(builder1, this.getConfigs().stream().map(Config::name).toList()))
                  .executes(ctx -> {
                     String name = (String)ctx.getArgument("name", String.class);
                     if (Templar.getInstance().getConfigManager().delete(name)) {
                        CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Конфиг ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" удален"));
                     } else {
                        CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Конфига не существует"));
                     }

                     return 1;
                  })
            )
      );
      builder.then(
         this.literal("list")
            .executes(
               context -> {
                  List<Config> configs = this.getConfigs();
                  if (configs.isEmpty()) {
                     CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список конфигов пуст"));
                     return 0;
                  }

                  CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список конфигов:"));

                  for (Config config : configs) {
                     String name = config.name();
                     MutableComponent base = Component.literal(ChatFormatting.WHITE + name + ChatFormatting.GRAY + " ");
                     MutableComponent load = ClientText.component("[Загрузить]")
                        .withStyle(ChatFormatting.GREEN)
                        .withStyle(
                           style -> style.withHoverEvent(new ShowText(ClientText.component("Загрузить конфиг")))
                              .withClickEvent(new RunCommand(".cfg load " + name))
                        );
                     MutableComponent delete = ClientText.component(" [Удалить]")
                        .withStyle(ChatFormatting.RED)
                        .withStyle(
                           style -> style.withHoverEvent(new ShowText(ClientText.component("Удалить конфиг")))
                              .withClickEvent(new RunCommand(".cfg delete " + name))
                        );
                     CreatePrefixUtil.send(base.append(load).append(delete));
                  }

                  return 1;
               }
            )
      );
      builder.then(this.literal("dir").executes(ctx -> {
         Path dir = Templar.getInstance().getConfigManager().configsDir;

         try {
            if (!Files.exists(dir)) {
               Files.createDirectories(dir);
            }

            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win")) {
               Runtime.getRuntime().exec("explorer " + dir.toAbsolutePath());
            } else if (os.contains("mac")) {
               Runtime.getRuntime().exec("open " + dir.toAbsolutePath());
            } else {
               Runtime.getRuntime().exec("xdg-open " + dir.toAbsolutePath());
            }
         } catch (Exception e) {
            e.printStackTrace();
         }

         return 1;
      }));
   }

   @Override
   public void handleClickEvent(String command) {
      if (command.startsWith(".cfg load ")) {
         String name = command.substring(".cfg load ".length()).trim();
         this.loadConfig(name);
      }

      if (command.startsWith(".cfg delete ")) {
         String name = command.substring(".cfg delete ".length()).trim();
         if (Templar.getInstance().getConfigManager().delete(name)) {
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Конфиг ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" удален"));
         }
      }
   }

   public void loadConfig(String name) {
      Templar.getInstance().getConfigManager().load(name);
      CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Конфиг ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" загружен"));
   }
}
