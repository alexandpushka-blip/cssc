package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.ui.ClickGui;
import tech.templar.ui.ScreenDrawCapture;
import tech.templar.util.render.HidesHudUtil;
import tech.templar.ui.ScreenTransitionInterceptor;

@Mixin(Gui.class)
public class GuiMixin {
   @Shadow
   @Final
   private Minecraft minecraft;

   @WrapOperation(
      method = "extractRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/Hud;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"
      )
   )
   private void templar$settingsHideHud(Hud hud, GuiGraphicsExtractor graphics, DeltaTracker delta, Operation<Void> original) {
      Screen screen = this.minecraft.gui.screen();
      if (!HidesHudUtil.hidesHud() && !(screen instanceof ClickGui)) {
         original.call(new Object[]{hud, graphics, delta});
      }
   }

   @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
   private void templar$animateScreenClosing(Screen requested, CallbackInfo ci) {
      if (requested instanceof ClickGui gui
         && (this.minecraft.gui.screen() == requested ? !gui.hasGameSession() : !gui.canOpen())) {
         ci.cancel();
         return;
      }
      if (ScreenTransitionInterceptor.intercept(this.minecraft.gui.screen(), requested)) {
         ci.cancel();
      }
   }

   @Inject(method = "setOverlay", at = @At("HEAD"))
   private void templar$closeClickGuiForLoading(net.minecraft.client.gui.screens.Overlay overlay, CallbackInfo ci) {
      if (overlay != null && this.minecraft.gui.screen() instanceof ClickGui gui) {
         gui.closeImmediately();
      }
   }

   @Inject(method = "setScreen", at = @At("TAIL"))
   private void templar$animateScreenOpening(Screen requested, CallbackInfo ci) {
      ScreenTransitionInterceptor.opened(this.minecraft.gui.screen());
   }

   @Inject(
      method = "extractRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/Hud;extractSavingIndicator(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"
      )
   )
   private void templar$closingContainer(
      DeltaTracker deltaTracker, boolean shouldRenderLevel, boolean resourcesLoaded, CallbackInfo ci, @Local GuiGraphicsExtractor graphics
   ) {
      ScreenDrawCapture.extract(graphics);
   }
}
