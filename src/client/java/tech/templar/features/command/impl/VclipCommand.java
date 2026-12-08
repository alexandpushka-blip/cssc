package tech.templar.features.command.impl;
import tech.templar.util.text.ClientText;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSource;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.network.SendPacketUtil;

@CommandInfo(name = "vclip", help = "Вертикально перемещает игрока: .vclip <блоки>")
public class VclipCommand extends CommandList {
   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.executes(
         context -> {
            CreatePrefixUtil.send(
               ChatFormatting.GRAY + ClientText.label("Использование: ") + ChatFormatting.WHITE + ClientText.label(".vclip <блоки>") + ChatFormatting.GRAY + ClientText.label(" (плюс — вверх, минус — вниз)")
            );
            return 1;
         }
      );
      builder.then(this.argument("blocks", DoubleArgumentType.doubleArg()).executes(context -> {
         this.clip(DoubleArgumentType.getDouble(context, "blocks"));
         return 1;
      }));
   }

   public void clip(double offset) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.getConnection() == null) {
         CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Команда доступна только в игре"));
      } else if (!Double.isFinite(offset)) {
         CreatePrefixUtil.send(ChatFormatting.RED + ClientText.label("Укажите корректное расстояние"));
      } else {
         double x = mc.player.getX();
         double y = mc.player.getY() + offset;
         double z = mc.player.getZ();
         SendPacketUtil.sendPacket(new Pos(x, y, z, false, mc.player.horizontalCollision));
         mc.player.setPos(x, y, z);
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Перемещение по Y: ") + ChatFormatting.WHITE + this.formatOffset(offset));
      }
   }

   public String formatOffset(double offset) {
      String value = offset == Math.rint(offset) ? Long.toString((long)offset) : Double.toString(offset);
      return offset > 0.0 ? "+" + value : value;
   }
}
