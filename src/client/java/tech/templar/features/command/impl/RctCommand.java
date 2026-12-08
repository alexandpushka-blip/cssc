package tech.templar.features.command.impl;
import tech.templar.util.text.ClientText;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSource;
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.util.render.RctAutoWarp;
import tech.templar.world.IsHolyWorldUtil;

@CommandInfo(name = "rct", help = "Авто-варп на лайт-анархию HolyWorld (/rct [1-74])")
public class RctCommand extends CommandList {
   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.executes(context -> {
         this.run(-1);
         return 1;
      });
      builder.then(this.literal("debug").executes(context -> {
         this.debug();
         return 1;
      }));
      builder.then(this.argument("anarchy", IntegerArgumentType.integer(1, 74)).executes(context -> {
         this.run((Integer)context.getArgument("anarchy", Integer.class));
         return 1;
      }));
   }

   public void debug() {
      CreatePrefixUtil.send(
         ChatFormatting.GRAY
            + "[RCT] holyworld="
            + ChatFormatting.WHITE
            + IsHolyWorldUtil.isHolyWorld()
            + ChatFormatting.GRAY
            + " anarchy="
            + ChatFormatting.WHITE
            + IsHolyWorldUtil.currentAnarchy()
            + ChatFormatting.GRAY
            + " pvp="
            + ChatFormatting.WHITE
            + IsHolyWorldUtil.isPvp()
      );
      RctAutoWarp.get().dumpMenu();
      List<String> lines = IsHolyWorldUtil.dump();
      if (lines.isEmpty()) {
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("[RCT] скорборд пуст"));
      } else {
         for (String line : lines) {
            CreatePrefixUtil.send(ChatFormatting.DARK_GRAY + "· " + ChatFormatting.WHITE + line);
         }
      }
   }

   public void run(int requested) {
      if (!IsHolyWorldUtil.isHolyWorld()) {
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label(" Не работает на этом ") + ChatFormatting.RED + ClientText.label("сервере"));
      } else if (IsHolyWorldUtil.isPvp()) {
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label(" Вы находитесь в режиме ") + ChatFormatting.RED + ClientText.label("пвп"));
      } else {
         int target = requested == -1 ? IsHolyWorldUtil.currentAnarchy() : requested;
         if (target > 0 && target <= 74) {
            RctAutoWarp.get().start(target);
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label(" Варп на лайт-анархию ") + ChatFormatting.RED + "#" + target);
         } else {
            CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label(" Не верный ") + ChatFormatting.RED + ClientText.label("лайт"));
         }
      }
   }
}
