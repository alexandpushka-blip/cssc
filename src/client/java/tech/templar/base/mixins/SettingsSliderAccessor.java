package tech.templar.base.mixins;

import net.minecraft.client.gui.components.AbstractSliderButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractSliderButton.class)
public interface SettingsSliderAccessor {
   @Accessor("value")
   double templar$value();

   @Invoker("setValue")
   void templar$setFraction(double value);
}
