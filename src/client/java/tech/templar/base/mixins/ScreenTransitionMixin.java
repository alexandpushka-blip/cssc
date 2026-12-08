package tech.templar.base.mixins;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.ui.ScreenDrawCapture;
import tech.templar.ui.ScreenTransitionInterceptor;
import tech.templar.ui.GuiTransitionState;

@Mixin(Screen.class)
public class ScreenTransitionMixin {
   @Unique
   private boolean templar$fading;
   @Unique
   private float templar$opacity;

   @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
   private void templar$beginTransition(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      Screen screen = (Screen)(Object)this;
      this.templar$fading = screen instanceof AbstractContainerScreen && ScreenTransitionInterceptor.supports(screen);
      if (this.templar$fading) {
         this.templar$opacity = ScreenTransitionInterceptor.progress(screen);
         GuiTransitionState.of(graphics.guiRenderState).begin(this.templar$opacity, true);
      }
   }

   @Inject(
      method = "extractRenderStateWithTooltipAndSubtitles",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;extractDeferredElements(IIF)V")
   )
   private void templar$captureDrawing(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      if (this.templar$fading) {
         ScreenDrawCapture.capture((Screen)(Object)this, graphics, this.templar$opacity, GuiTransitionState.of(graphics.guiRenderState).finishCapture());
      }
   }

   @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
   private void templar$endTransition(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      if (this.templar$fading) {
         GuiTransitionState.of(graphics.guiRenderState).end();
         this.templar$fading = false;
      }
   }
}
