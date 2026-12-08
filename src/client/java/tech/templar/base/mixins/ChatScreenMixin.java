package tech.templar.base.mixins;
import tech.templar.ui.Screen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.features.module.visuals.ViewModel;
import tech.templar.ui.ThemeManager;
import tech.templar.features.command.PrivateCommandFilter;
import tech.templar.ui.HudManager;
import tech.templar.ui.ScreenTransitionInterceptor;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
   @Shadow
   protected EditBox input;
   @Shadow
   private CommandSuggestions commandSuggestions;
   @Unique
   private static final String TEMPLAR_HIDDEN_LABEL = "Hidden";
   @Unique
   private float templar$inputOffset;

   @Inject(method = "extractRenderState", at = @At("HEAD"))
   private void templar$prepareInputAnimation(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      this.templar$inputOffset = 14.0F * (1.0F - ScreenTransitionInterceptor.progress((ChatScreen)(Object)this));
      int alpha = Math.round(255.0F * (1.0F - this.templar$inputOffset / 14.0F));
      this.input.setTextColor(alpha << 24 | 14737632);
   }

   @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
   private void templar$animateInputBackground(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color, Operation<Void> original) {
      graphics.pose().pushMatrix();
      graphics.pose().translate(0.0F, this.templar$inputOffset);

      try {
         int alpha = Math.round((color >>> 24) * (1.0F - this.templar$inputOffset / 14.0F));
         original.call(new Object[]{graphics, x1, y1, x2, y2, alpha << 24 | color & 16777215});
      } finally {
         graphics.pose().popMatrix();
      }
   }

   @WrapOperation(
      method = "extractRenderState",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V")
   )
   private void templar$animateInput(ChatScreen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tick, Operation<Void> original) {
      graphics.pose().pushMatrix();
      graphics.pose().translate(0.0F, this.templar$inputOffset);

      try {
         original.call(new Object[]{screen, graphics, mouseX, mouseY - Math.round(this.templar$inputOffset), tick});
      } finally {
         graphics.pose().popMatrix();
      }
   }

   @WrapOperation(
      method = "extractRenderState",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/CommandSuggestions;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"
      )
   )
   private void templar$animateSuggestions(CommandSuggestions suggestions, GuiGraphicsExtractor graphics, int mouseX, int mouseY, Operation<Void> original) {
      graphics.pose().pushMatrix();
      graphics.pose().translate(0.0F, this.templar$inputOffset);

      try {
         original.call(new Object[]{suggestions, graphics, mouseX, mouseY - Math.round(this.templar$inputOffset)});
      } finally {
         graphics.pose().popMatrix();
      }
   }

   @WrapOperation(
      method = "mouseClicked",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/CommandSuggestions;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;)Z"
      )
   )
   private boolean templar$clickAnimatedSuggestion(CommandSuggestions suggestions, MouseButtonEvent event, Operation<Boolean> original) {
      float offset = 14.0F * (1.0F - ScreenTransitionInterceptor.progress((ChatScreen)(Object)this));
      return (Boolean)original.call(new Object[]{suggestions, new MouseButtonEvent(event.x(), event.y() - offset, event.buttonInfo())});
   }

   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
   private void templar$ignoreClosingKeys(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
      if (ScreenTransitionInterceptor.isClosing((ChatScreen)(Object)this)) {
         cir.setReturnValue(true);
      }
   }

   @Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
   private void templar$preventDuplicateSubmit(String message, boolean history, CallbackInfo ci) {
      if (ScreenTransitionInterceptor.isClosing((ChatScreen)(Object)this)) {
         ci.cancel();
      }
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void templar$initHiddenInput(CallbackInfo ci) {
      ChatScreen screen = (ChatScreen)(Object)this;
      this.input.setWidth(Math.max(24, screen.width - this.input.getX()));
   }

   @Inject(method = "formatChat", at = @At("HEAD"), cancellable = true)
   private void templar$maskPrivateCommand(String visibleText, int displayOffset, CallbackInfoReturnable<FormattedCharSequence> cir) {
      if (PrivateCommandFilter.hidden() && this.input != null) {
         int privateFrom = PrivateCommandFilter.privateArgumentsStart(this.input.getValue());
         if (privateFrom >= 0 && displayOffset + visibleText.length() > privateFrom) {
            char[] masked = visibleText.toCharArray();

            for (int index = 0; index < masked.length; index++) {
               if (displayOffset + index >= privateFrom && !Character.isWhitespace(masked[index])) {
                  masked[index] = 8226;
               }
            }

            cir.setReturnValue(FormattedCharSequence.forward(new String(masked), Style.EMPTY));
         }
      }
   }

   @Inject(method = "extractRenderState", at = @At("TAIL"))
   private void templar$renderHiddenInput(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      ChatScreen screen = (ChatScreen)(Object)this;
      int x = templar$hiddenX(screen);
      int y = templar$hiddenY(screen);
      boolean hovered = templar$insideHidden(screen, mouseX, mouseY);
      graphics.fill(x - 3, y - 2, screen.width - 2, y + 11, hovered ? -1340071376 : -1711276032);
      graphics.fill(x, y, x + 9, y + 9, -535554528);
      graphics.outline(x, y, 9, 9, PrivateCommandFilter.hidden() ? ThemeManager.primary() : (hovered ? -2762262 : -7761754));
      if (PrivateCommandFilter.hidden()) {
         int accent = ThemeManager.primary();
         graphics.fill(x + 2, y + 2, x + 7, y + 7, accent);
         graphics.fill(x + 3, y + 3, x + 6, y + 6, -657665);
      }

      graphics.text(screen.getFont(), "Hidden", x + 13, y + 1, PrivateCommandFilter.hidden() ? -1 : (hovered ? -1709837 : -5130552), true);
   }

   @Inject(method = "mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z", at = @At("HEAD"), cancellable = true)
   private void templar$viewModelClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
      ChatScreen screen = (ChatScreen)(Object)this;
      if (ScreenTransitionInterceptor.isClosing(screen)) {
         cir.setReturnValue(true);
      } else if (event.button() == 0 && templar$insideHidden(screen, event.x(), event.y())) {
         PrivateCommandFilter.toggle();
         this.commandSuggestions.updateCommandInfo();
         AbstractWidget.playButtonClickSound(Minecraft.getInstance().getSoundManager());
         this.input.setFocused(true);
         cir.setReturnValue(true);
      } else if (ViewModel.editorMouseClicked(event.x(), event.y(), event.button())) {
         HudManager.suppressViewModelClick();
         cir.setReturnValue(true);
      }
   }

   @Inject(method = "mouseScrolled(DDDD)Z", at = @At("HEAD"), cancellable = true)
   private void templar$viewModelScroll(double mouseX, double mouseY, double deltaX, double deltaY, CallbackInfoReturnable<Boolean> cir) {
      if (ViewModel.editorScrolled(mouseX, mouseY, deltaY)) {
         cir.setReturnValue(true);
      }
   }

   @Unique
   private static int templar$hiddenWidth(ChatScreen screen) {
      return 13 + screen.getFont().width("Hidden");
   }

   @Unique
   private static int templar$hiddenX(ChatScreen screen) {
      return Math.max(4, screen.width - templar$hiddenWidth(screen) - 5);
   }

   @Unique
   private static int templar$hiddenY(ChatScreen screen) {
      return screen.height - 27 + Math.round(14.0F * (1.0F - ScreenTransitionInterceptor.progress(screen)));
   }

   @Unique
   private static boolean templar$insideHidden(ChatScreen screen, double mouseX, double mouseY) {
      int x = templar$hiddenX(screen);
      int y = templar$hiddenY(screen);
      return mouseX >= x - 3 && mouseX < screen.width - 2 && mouseY >= y - 2 && mouseY < y + 11;
   }
}
