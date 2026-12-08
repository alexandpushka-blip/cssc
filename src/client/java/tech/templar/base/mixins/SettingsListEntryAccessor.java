package tech.templar.base.mixins;

import java.util.List;
import net.minecraft.client.gui.components.OptionsList.OptionInstanceWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.gui.components.OptionsList$Entry")
public interface SettingsListEntryAccessor {
   @Accessor("children")
   List<OptionInstanceWidget> templar$options();
}
