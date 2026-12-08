package tech.templar.base.mixins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.util.SmoothDouble;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.base.setting.ActionType;
import tech.templar.base.setting.Bind;
import tech.templar.util.net.Look;
import tech.templar.util.net.Mouse;
import tech.templar.ui.HudManager;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
   @Shadow
   @Final
   private Minecraft minecraft;
   @Shadow
   private double accumulatedDX;
   @Shadow
   private double accumulatedDY;
   @Shadow
   @Final
   private SmoothDouble smoothTurnX;
   @Shadow
   @Final
   private SmoothDouble smoothTurnY;

   @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
   private void onTurnMouse(double mousea, CallbackInfo ci) {
      if (this.minecraft.player != null) {
         double ss = (Double)this.minecraft.options.sensitivity().get() * 0.6F + 0.2F;
         double sensitivityMod = ss * ss * ss;
         double sens = sensitivityMod * 8.0;
         double xo;
         double yo;
         if (this.minecraft.options.smoothCamera) {
            double dx = this.smoothTurnX.getNewDeltaValue(this.accumulatedDX * sens, mousea * sens);
            double dy = this.smoothTurnY.getNewDeltaValue(this.accumulatedDY * sens, mousea * sens);
            xo = dx;
            yo = dy;
         } else if (this.minecraft.options.getCameraType().isFirstPerson() && this.minecraft.player.isScoping()) {
            this.smoothTurnX.reset();
            this.smoothTurnY.reset();
            xo = this.accumulatedDX * sensitivityMod;
            yo = this.accumulatedDY * sensitivityMod;
         } else {
            this.smoothTurnX.reset();
            this.smoothTurnY.reset();
            xo = this.accumulatedDX * sens;
            yo = this.accumulatedDY * sens;
         }

         int invert = this.minecraft.options.invertMouseY().get() ? -1 : 1;
         double cameraPitch = yo * invert;
         Look event = new Look(xo, cameraPitch);
         event.post();
         if (this.minecraft.player != null && !event.isCancelled()) {
            this.minecraft.getTutorial().onMouse(xo, yo);
            this.minecraft.player.turn(this.minecraft.options.invertMouseX().get() ? -event.getYaw() : event.getYaw(), event.getPitch());
         }

         ci.cancel();
      }
   }

   @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
   private void onMouseButton(long handle, MouseButtonInfo rawButtonInfo, int action, CallbackInfo ci) {
      if (rawButtonInfo.button() == 0 && action == 1 && this.minecraft.gui.screen() == null && this.minecraft.player != null) {
         double framebufferScaleX = this.minecraft.getWindow().getWidth() / (double)Math.max(1, this.minecraft.getWindow().getScreenWidth());
         double framebufferScaleY = this.minecraft.getWindow().getHeight() / (double)Math.max(1, this.minecraft.getWindow().getScreenHeight());
         double mouseX = this.minecraft.mouseHandler.xpos() * framebufferScaleX;
         double mouseY = this.minecraft.mouseHandler.ypos() * framebufferScaleY;
         if (HudManager.clickMusicBar(mouseX, mouseY)) {
            ci.cancel();
            return;
         }
      }
      new Mouse(new Bind(rawButtonInfo.button(), action == 0 ? ActionType.HOLD : ActionType.TOGGLE)).post();
   }

}
