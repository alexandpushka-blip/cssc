package tech.templar.features.command.impl;
import tech.templar.util.text.ClientText;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSource;
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.util.player.PilotNavigator;
import tech.templar.ui.GpsTargetOverlay;

@CommandInfo(name = "pilot", help = "Автопилот на элитрах к координатам или GPS-метке")
public final class PilotCommand extends CommandList {
   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.executes(ctx -> {
         if (!GpsTargetOverlay.INSTANCE.isEnabled()) {
            usage();
            return 1;
         } else {
            PilotNavigator.INSTANCE.start(GpsTargetOverlay.INSTANCE.getTargetX(), GpsTargetOverlay.INSTANCE.getTargetZ());
            return 1;
         }
      });
      builder.then(this.literal("off").executes(ctx -> {
         PilotNavigator.INSTANCE.stop();
         return 1;
      }));
      builder.then(this.literal("stop").executes(ctx -> {
         PilotNavigator.INSTANCE.stop();
         return 1;
      }));
      builder.then(
         this.argument("x", DoubleArgumentType.doubleArg(-3.0E7, 3.0E7)).then(this.argument("z", DoubleArgumentType.doubleArg(-3.0E7, 3.0E7)).executes(ctx -> {
            double x = DoubleArgumentType.getDouble(ctx, "x");
            double z = DoubleArgumentType.getDouble(ctx, "z");
            GpsTargetOverlay.INSTANCE.setTarget(x, z);
            GpsTargetOverlay.INSTANCE.setEnabled(true);
            PilotNavigator.INSTANCE.start(x, z);
            return 1;
         }))
      );
   }

   public static void usage() {
      CreatePrefixUtil.send(
         ChatFormatting.GRAY
            + ClientText.label("Использование: ")
            + ChatFormatting.WHITE
            + ".pilot <x> <z>"
            + ChatFormatting.GRAY
            + ClientText.label(" или ")
            + ChatFormatting.WHITE
            + ".pilot"
            + ChatFormatting.GRAY
            + ClientText.label(" для текущей GPS-метки")
      );
   }
}
