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
import tech.templar.features.command.StaffAddArgumentType;
import tech.templar.features.command.StaffArgumentType;
import tech.templar.util.player.Staff;

@CommandInfo(name = "staff", help = "Управление списком модераторов")
public class StaffCommand extends CommandList {
   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.then(this.literal("add").then(this.argument("name", new StaffAddArgumentType()).executes(context -> {
         String name = (String)context.getArgument("name", String.class);
         Templar.getInstance().getStaffManager().addStaff(name);
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Игрок ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" добавлен в список модераторов"));
         return 1;
      })));
      builder.then(this.literal("remove").then(this.argument("name", new StaffArgumentType()).executes(context -> {
         String name = (String)context.getArgument("name", String.class);
         if (Templar.getInstance().getStaffManager().removeStaff(name)) {
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Игрок ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" удален из списка модераторов"));
         }

         return 1;
      })));
      builder.then(
         this.literal("list")
            .executes(
               context -> {
                  if (Templar.getInstance().getStaffManager().getStaffList().isEmpty()) {
                     CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список модераторов пуст"));
                     return 0;
                  }

                  CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список модераторов:"));

                  for (Staff staff : Templar.getInstance().getStaffManager().getStaffList()) {
                     String name = staff.name();
                     MutableComponent base = Component.literal(ChatFormatting.WHITE + name + " ").withStyle(ChatFormatting.GRAY);
                     MutableComponent remove = ClientText.component("[Удалить]")
                        .withStyle(ChatFormatting.RED)
                        .withStyle(
                           style -> style.withHoverEvent(new ShowText(ClientText.component("Удалить из списка модераторов")))
                              .withClickEvent(new RunCommand(".staff remove " + name))
                        );
                     CreatePrefixUtil.send(base.append(remove));
                  }

                  return 1;
               }
            )
      );
      builder.then(this.literal("clear").executes(context -> {
         if (Templar.getInstance().getStaffManager().getStaffList().isEmpty()) {
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список модераторов пуст"));
            return 0;
         } else {
            Templar.getInstance().getStaffManager().clearStaff();
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Список модераторов очищен"));
            return 1;
         }
      }));
   }

   @Override
   public void handleClickEvent(String command) {
      if (command.startsWith(".staff remove ")) {
         String name = command.substring(".staff remove ".length()).trim();
         if (Templar.getInstance().getStaffManager().removeStaff(name)) {
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Игрок ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" удален из модераторов"));
         }
      }
   }
}
