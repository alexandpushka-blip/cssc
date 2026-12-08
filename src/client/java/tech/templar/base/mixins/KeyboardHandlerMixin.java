package tech.templar.base.mixins;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.base.setting.ActionType;
import tech.templar.base.setting.Bind;
import tech.templar.base.event.GetBindEvent;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {
   @Inject(
      method = "keyPress",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/FramerateLimitTracker;onInputReceived()V", shift = Shift.BEFORE)
   )
   public void onKeyPress(long handle, int action, KeyEvent event, CallbackInfo ci) {
      if (event.key() != -1 && action != 2) {
         new GetBindEvent(new Bind(event.key(), action == 0 ? ActionType.HOLD : ActionType.TOGGLE)).post();
      }
   }
}
