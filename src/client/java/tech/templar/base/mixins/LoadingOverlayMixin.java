package tech.templar.base.mixins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
   @Shadow
   @Final
   private Minecraft minecraft;
   @Shadow
   @Final
   private ReloadInstance reload;
   @Shadow
   @Final
   private boolean fadeIn;
   @Shadow
   private float currentProgress;
   @Shadow
   private long fadeOutStart;
   @Shadow
   private long fadeInStart;

   @Inject(method = "tick", at = @At("HEAD"))
   private void templar$startLoadingFade(CallbackInfo ci) {
      if (this.fadeIn && this.fadeInStart == -1L) {
         this.fadeInStart = Util.getMillis();
      }
   }

   @Inject(method = "tick", at = @At("TAIL"))
   private void templar$finishLoadingFade(CallbackInfo ci) {
      if (this.fadeOutStart != -1L && Util.getMillis() - this.fadeOutStart >= 2000L && this.minecraft.gui.overlay() == ((LoadingOverlay)(Object)this)) {
         this.minecraft.gui.setOverlay(null);
      }
   }

   @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
   private void templar$customLoadingScreen(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      long now = Util.getMillis();
      if (this.fadeIn && this.fadeInStart == -1L) {
         this.fadeInStart = now;
      }

      ((LoadingOverlay)(Object)this).tick();
      float fadeOut = this.fadeOutStart > -1L ? (float)(now - this.fadeOutStart) / 1000.0F : -1.0F;
      float fadeInTime = this.fadeInStart > -1L ? (float)(now - this.fadeInStart) / 500.0F : -1.0F;
      if (fadeOut >= 1.0F) {
         if (this.minecraft.gui.screen() != null) {
            this.minecraft.gui.screen().extractRenderStateWithTooltipAndSubtitles(extractor, 0, 0, delta);
         }
      } else if (this.fadeIn && fadeInTime < 1.0F && this.minecraft.gui.screen() != null) {
         this.minecraft.gui.screen().extractRenderStateWithTooltipAndSubtitles(extractor, mouseX, mouseY, delta);
      }

      this.currentProgress = this.reload.isDone() ? 1.0F : Mth.clamp(this.currentProgress * 0.95F + this.reload.getActualProgress() * 0.05F, 0.0F, 1.0F);
      if (fadeOut >= 2.0F && this.minecraft.gui.overlay() == ((LoadingOverlay)(Object)this)) {
         this.minecraft.gui.setOverlay(null);
      }

      ci.cancel();
   }
}
