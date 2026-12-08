package tech.templar.features.command.impl;
import tech.templar.util.text.ClientText;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.commands.CommandSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.RunCommand;
import tech.templar.Templar;
import tech.templar.auth.AltManager;
import tech.templar.auth.Alts;
import tech.templar.render.BlurAware;
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.util.player.SwitchToOfflineUtil;

@CommandInfo(name = "altmanager", help = "Управление никами: смена, список, переподключение")
public final class AltmanagerCommand extends CommandList implements BlurAware {
   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.then(this.argument("nick", StringArgumentType.word()).executes(context -> {
         String nick = ((String)context.getArgument("nick", String.class)).trim();
         if (nick.isEmpty()) {
            CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Укажи ник"));
            return 0;
         } else {
            reconnectAs(nick, true);
            return 1;
         }
      }));
      builder.then(this.literal("list").executes(context -> {
         this.showList();
         return 1;
      }));
      builder.then(this.literal("add").then(this.argument("nick", StringArgumentType.word()).executes(context -> {
         String nick = ((String)context.getArgument("nick", String.class)).trim();
         AltManager mgr = Templar.getInstance().getAltManager();
         Alts added = mgr.addAlt(nick);
         if (added == null) {
            CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Неверный ник"));
         } else {
            Templar.getInstance().getConfigManager().save("autocfg");
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Добавлен: ") + ChatFormatting.WHITE + added.getName());
         }

         return 1;
      })));
      builder.then(this.literal("remove").then(this.argument("nick", StringArgumentType.word()).executes(context -> {
         String nick = ((String)context.getArgument("nick", String.class)).trim();
         AltManager mgr = Templar.getInstance().getAltManager();
         boolean removed = false;

         for (Alts alt : new ArrayList<>(mgr.getAlts())) {
            if (alt.getName().equalsIgnoreCase(nick)) {
               if (alt.isMicrosoft()) {
                  CreatePrefixUtil.send(ClientText.label("Удаление Microsoft-аккаунта доступно с подтверждением в главном меню."));
                  return 1;
               }

               mgr.removeAlt(alt);
               removed = true;
               break;
            }
         }

         if (removed) {
            Templar.getInstance().getConfigManager().save("autocfg");
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Удалён: ") + ChatFormatting.WHITE + nick);
         } else {
            CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Ник «") + nick + ClientText.label("» не найден"));
         }

         return 1;
      })));
      builder.executes(context -> {
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Использование:"));
         CreatePrefixUtil.send(ChatFormatting.WHITE + ClientText.label(".altmanager <ник>") + ChatFormatting.GRAY + ClientText.label(" — сменить ник и переподключиться"));
         CreatePrefixUtil.send(ChatFormatting.WHITE + ".altmanager list" + ChatFormatting.GRAY + ClientText.label(" — список ников"));
         CreatePrefixUtil.send(ChatFormatting.WHITE + ClientText.label(".altmanager add <ник>") + ChatFormatting.GRAY + " / " + ChatFormatting.WHITE + ClientText.label("remove <ник>"));
         return 1;
      });
   }

   public void showList() {
      List<Alts> alts = Templar.getInstance().getAltManager().getSortedAlts();
      String active = Templar.getInstance().getAltManager().getActiveName();
      if (alts.isEmpty()) {
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список пуст. Добавь: ") + ChatFormatting.WHITE + ClientText.label(".altmanager add <ник>"));
      } else {
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Альты (") + alts.size() + ClientText.label(") — кликни для входа:"));

         for (Alts alt : alts) {
            boolean isCurrent = alt.getName().equalsIgnoreCase(active) && alt.getName().equalsIgnoreCase(mc.getUser().getName());
            ChatFormatting nameColor = isCurrent ? ChatFormatting.GREEN : ChatFormatting.WHITE;
            String prefix = isCurrent ? "▶ " : (alt.isPinned() ? "★ " : "  ");
            MutableComponent line = Component.literal(prefix).withStyle(isCurrent ? ChatFormatting.GREEN : ChatFormatting.GRAY);
            MutableComponent nickComp = Component.literal(alt.getName())
               .withStyle(nameColor)
               .withStyle(style -> style.withClickEvent(new RunCommand(".altmanager " + alt.getName())).withUnderlined(false));
            line.append(nickComp);
            if (!alt.getDate().isEmpty()) {
               line.append(Component.literal("  " + alt.getDate()).withStyle(ChatFormatting.DARK_GRAY));
            }

            CreatePrefixUtil.send(line);
         }
      }
   }

   public static void reconnectAs(String nick, boolean saveToList) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null) {
         for (Alts alt : Templar.getInstance().getAltManager().getAlts()) {
            if (alt.isMicrosoft() && alt.getName().equalsIgnoreCase(nick)) {
               CreatePrefixUtil.send(ClientText.label("Microsoft-аккаунт: выйди в главное меню и выполни лицензированный вход."));
               return;
            }
         }

         ServerData server = mc.getCurrentServer();
         if (server == null) {
            CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Ты не на сервере"));
         } else {
            if (saveToList) {
               AltManager mgr = Templar.getInstance().getAltManager();
               mgr.addAlt(nick);
               mgr.setActiveName(nick);
               Templar.getInstance().getConfigManager().save("autocfg");
            }

            SwitchToOfflineUtil.switchToOffline(nick);
            CreatePrefixUtil.send(
               ChatFormatting.GRAY + ClientText.label("Захожу как ") + ChatFormatting.WHITE + nick + ChatFormatting.GRAY + ClientText.label(" на ") + ChatFormatting.WHITE + server.ip
            );
            mc.execute(() -> {
               if (mc.getConnection() != null) {
                  mc.getConnection().getConnection().disconnect(Component.translatable("disconnect.reconnect"));
               }

               ConnectScreen.startConnecting(null, mc, ServerAddress.parseString(server.ip), server, false, null);
            });
         }
      }
   }

   @Override
   public void handleClickEvent(String command) {
      if (command.startsWith(".altmanager ")) {
         String nick = command.substring(".altmanager ".length()).trim();
         if (!nick.isEmpty() && !nick.equals("list") && !nick.equals("add") && !nick.equals("remove")) {
            reconnectAs(nick, true);
         }
      }
   }
}
