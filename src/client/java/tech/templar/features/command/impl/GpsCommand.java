package tech.templar.features.command.impl;
import tech.templar.util.text.ClientText;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSource;
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.ui.GpsTargetOverlay;

@CommandInfo(name = "gps", help = "Ставит GPS на координаты")
public class GpsCommand extends CommandList {
   public static void setGps(double x, double z) {
      GpsTargetOverlay.INSTANCE.setTarget(x, z);
      GpsTargetOverlay.INSTANCE.setEnabled(true);
      CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("GPS установлен на ") + ChatFormatting.WHITE + "X: " + (int)x + " Z: " + (int)z);
   }

   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.executes(
         ctx -> {
            CreatePrefixUtil.send(
               ChatFormatting.GRAY
                  + ClientText.label("Использование: ")
                  + ChatFormatting.WHITE
                  + ".gps <x> <z>"
                  + ChatFormatting.GRAY
                  + ", "
                  + ChatFormatting.WHITE
                  + ".gps off"
                  + ChatFormatting.GRAY
                  + ClientText.label(" или ")
                  + ChatFormatting.WHITE
                  + ClientText.label(".gps remove <ник>")
            );
            return 1;
         }
      );
      builder.then(this.literal("off").executes(ctx -> {
         GpsTargetOverlay.INSTANCE.setEnabled(false);
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("GPS отключен"));
         return 1;
      }));
      builder.then(
         this.literal("remove")
            .then(
               this.argument("name", StringArgumentType.word())
                  .executes(
                     ctx -> {
                        String name = StringArgumentType.getString(ctx, "name");
                        boolean removed = GpsTargetOverlay.INSTANCE.removePlayerTarget(name);
                        CreatePrefixUtil.send(
                           removed
                              ? ChatFormatting.GRAY + ClientText.label("GPS-метка игрока ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" удалена")
                              : ChatFormatting.GRAY + ClientText.label("GPS-метка игрока ") + ChatFormatting.WHITE + name + ChatFormatting.GRAY + ClientText.label(" не найдена")
                        );
                        return 1;
                     }
                  )
            )
      );
      builder.then(this.argument("x", DoubleArgumentType.doubleArg()).then(this.argument("z", DoubleArgumentType.doubleArg()).executes(ctx -> {
         double x = DoubleArgumentType.getDouble(ctx, "x");
         double z = DoubleArgumentType.getDouble(ctx, "z");
         setGps(x, z);
         return 1;
      })));
   }

   @Override
   public void handleClickEvent(String command) {
      if (command != null && command.startsWith(".gps ")) {
         String[] parts = command.trim().split("\\s+");
         if (parts.length == 3) {
            try {
               setGps(Double.parseDouble(parts[1]), Double.parseDouble(parts[2]));
            } catch (NumberFormatException numberFormatException) {
            }
         }
      }
   }
}
