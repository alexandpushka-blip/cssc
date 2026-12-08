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
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.util.player.Friend;
import tech.templar.features.command.FriendArgumentType;
import tech.templar.features.command.FriendAddArgumentType;

@CommandInfo(name = "friend", help = "Управление списком друзей")
public class FriendCommand extends CommandList {
   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.then(this.literal("add").then(this.argument("name", new FriendAddArgumentType()).executes(context -> {
         String name = (String)context.getArgument("name", String.class);
         Templar.getInstance().getFriendManager().addFriend(name);
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Игрок ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" добавлен в друзья"));
         return 1;
      })));
      builder.then(this.literal("remove").then(this.argument("name", new FriendArgumentType()).executes(context -> {
         String name = (String)context.getArgument("name", String.class);
         Templar.getInstance().getFriendManager().removeFriend(name);
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Игрок ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" удален из друзей"));
         return 1;
      })));
      builder.then(
         this.literal("list")
            .executes(
               context -> {
                  if (Templar.getInstance().getFriendManager().getFriends().isEmpty()) {
                     CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список друзей пуст"));
                     return 0;
                  }

                  CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список друзей:"));

                  for (Friend friend : Templar.getInstance().getFriendManager().getFriends()) {
                     String name = friend.getName();
                     MutableComponent base = Component.literal(ChatFormatting.WHITE + name + " ").withStyle(ChatFormatting.GRAY);
                     MutableComponent remove = ClientText.component("[Удалить]")
                        .withStyle(ChatFormatting.RED)
                        .withStyle(
                           style -> style.withHoverEvent(new ShowText(ClientText.component("Удалить из друзей")))
                              .withClickEvent(new RunCommand(".friend remove " + name))
                        );
                     CreatePrefixUtil.send(base.append(remove));
                  }

                  return 1;
               }
            )
      );
      builder.then(this.literal("clear").executes(context -> {
         if (Templar.getInstance().getFriendManager().getFriends().isEmpty()) {
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список друзей пуст"));
            return 0;
         } else {
            Templar.getInstance().getFriendManager().clearFriends();
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список друзей очищен"));
            return 1;
         }
      }));
   }

   @Override
   public void handleClickEvent(String command) {
      if (command.startsWith(".friend remove ")) {
         String name = command.substring(".friend remove ".length()).trim();
         if (Templar.getInstance().getFriendManager().removeFriend(name)) {
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Игрок ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" удален из друзей"));
         }
      }
   }
}
