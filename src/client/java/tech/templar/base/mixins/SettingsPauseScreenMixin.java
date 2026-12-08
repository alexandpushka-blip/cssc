package tech.templar.base.mixins;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.util.ui.Controller;
import tech.templar.config.SettingsStyleStore;

@Mixin(PauseScreen.class)
public abstract class SettingsPauseScreenMixin {
   @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
   private void templar$pauseBackground(GuiGraphicsExtractor graphics, int x, int y, float delta, CallbackInfo ci) {
      Controller controller = SettingsStyleStore.current();
      if (controller != null && controller.screen() == ((Screen)(Object)this)) {
         ci.cancel();
      }
   }
}
