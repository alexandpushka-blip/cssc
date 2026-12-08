package tech.templar.base.mixins;

import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OptionsSubScreen.class)
public interface SettingsSubScreenAccessor {
   @Accessor("list")
   OptionsList templar$optionsList();

   @Accessor("lastScreen")
   Screen templar$lastScreen();
}
