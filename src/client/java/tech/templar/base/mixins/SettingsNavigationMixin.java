package tech.templar.base.mixins;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import tech.templar.config.ConfigUtil;
import tech.templar.ui.RegisterNativeScreenUtil;

@Mixin(Gui.class)
public abstract class SettingsNavigationMixin {
   @Shadow
   public abstract Screen screen();

   @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private Screen templar$settingsNavigation(Screen requested) {
      Screen destination = ConfigUtil.modernDestination(requested);
      RegisterNativeScreenUtil.navigating(this.screen(), destination);
      return destination;
   }
}
