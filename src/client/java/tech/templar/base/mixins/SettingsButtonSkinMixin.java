package tech.templar.base.mixins;

import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.ui.PauseMenuCapture;

@Mixin(AbstractButton.class)
public class SettingsButtonSkinMixin {
   @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
   private void templar$modernButton(GuiGraphicsExtractor graphics, int x, int y, float delta, CallbackInfo ci) {
      if (PauseMenuCapture.capture((AbstractWidget)(Object)this)) {
         ci.cancel();
      }
   }

   @Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
   private void templar$modernNativeButtonBackground(GuiGraphicsExtractor graphics, CallbackInfo ci) {
      if (PauseMenuCapture.captureBackground((AbstractWidget)(Object)this, graphics)) {
         ci.cancel();
      }
   }

   @Inject(method = "extractDefaultLabel", at = @At("HEAD"), cancellable = true)
   private void templar$modernPauseLabel(ActiveTextCollector output, CallbackInfo ci) {
      if (PauseMenuCapture.capturePauseLabel((AbstractWidget)(Object)this)) {
         ci.cancel();
      }
   }
}
