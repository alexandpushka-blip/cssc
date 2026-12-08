package tech.templar.features.command.impl;
import tech.templar.util.text.ClientText;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSource;
import tech.templar.render.BlurAware;
import tech.templar.features.command.CommandInfo;
import tech.templar.features.command.CommandList;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.ui.MacroEditorScreen;

@CommandInfo(name = "macrogui", help = "Окно макросов: добавление, удаление, порядок")
public final class MacroguiCommand extends CommandList implements BlurAware {
   @Override
   public void build(LiteralArgumentBuilder<CommandSource> builder) {
      builder.executes(context -> {
         mc.execute(() -> mc.gui.setScreen(new MacroEditorScreen()));
         CreatePrefixUtil.send(ChatFormatting.GRAY + ClientText.label("Окно макросов открыто"));
         return 1;
      });
   }
}
