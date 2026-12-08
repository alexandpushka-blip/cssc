package tech.templar.base.mixins;

import java.util.function.Function;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.CycleButton.DisplayState;
import net.minecraft.client.gui.components.CycleButton.OnValueChange;
import net.minecraft.client.gui.components.CycleButton.SpriteSupplier;
import net.minecraft.client.gui.components.CycleButton.ValueListSupplier;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CycleButton.class)
public interface SettingsCycleAccessor {
   @Accessor("name")
   Component templar$name();

   @Accessor("valueStringifier")
   Function<Object, Component> templar$stringifier();

   @Accessor("displayState")
   DisplayState templar$displayState();

   @Accessor("spriteSupplier")
   SpriteSupplier<Object> templar$spriteSupplier();

   @Accessor("values")
   ValueListSupplier<Object> templar$values();

   @Accessor("onValueChange")
   OnValueChange<Object> templar$onValueChange();
}
