package tech.templar.base.mixins;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiGraphicsExtractor.HoveredTextEffects;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.AbstractWidget.WithInactiveMessage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.ui.PauseMenuCapture;

@Mixin(AbstractSliderButton.class)
public abstract class SettingsSliderSkinMixin extends WithInactiveMessage {
   protected SettingsSliderSkinMixin(int x, int y, int width, int height, Component message) {
      super(x, y, width, height, message);
   }

   @Shadow
   protected abstract void handleCursor(GuiGraphicsExtractor guiGraphicsExtractor);

   @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
   private void templar$modernSlider(GuiGraphicsExtractor graphics, int x, int y, float delta, CallbackInfo ci) {
      AbstractWidget widget = (AbstractWidget)this;
      if (PauseMenuCapture.capture(widget)) {
         ci.cancel();
      } else if (PauseMenuCapture.captureBackground(widget, graphics)) {
         this.extractScrollingStringOverContents(graphics.textRendererForWidget(widget, HoveredTextEffects.NONE), widget.getMessage(), 2);
         this.handleCursor(graphics);
         ci.cancel();
      }
   }
}
