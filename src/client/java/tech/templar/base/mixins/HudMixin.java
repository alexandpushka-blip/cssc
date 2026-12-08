package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.ui.ClickGui;

@Mixin(Hud.class)
public class HudMixin {
   @Shadow
   @Final
   private Minecraft minecraft;
   @Shadow
   @Final
   private PlayerTabOverlay tabList;
   @Unique
   private static final Identifier TEMPLAR$FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty");
   @Unique
   private static final Identifier TEMPLAR$FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
   @Unique
   private static final Identifier TEMPLAR$FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
   @Unique
   private static final Identifier TEMPLAR$HOTBAR_SELECTION = Identifier.withDefaultNamespace("hud/hotbar_selection");

   @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
   private void templar$hideCrosshairOnClientScreens(CallbackInfo ci) {
       if (this.minecraft.gui.screen() instanceof ClickGui) {
          ci.cancel();
       }
   }

   @WrapOperation(
      method = "extractCrosshair",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
         ordinal = 0
      )
   )
   private void templar$centerCrosshair(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite,
                                      int x, int y, int width, int height, Operation<Void> original) {
      // The GUI projection uses the fractional framebuffer / GUI scale size;
      // guiWidth()/guiHeight() are rounded up and can move the visual center.
      var window = this.minecraft.getWindow();
      double scaledWidth = window.getWidth() / (double)window.getGuiScale();
      double scaledHeight = window.getHeight() / (double)window.getGuiScale();
      float dx = (float)(scaledWidth / 2.0 - (x + width / 2.0));
      float dy = (float)(scaledHeight / 2.0 - (y + height / 2.0));
      graphics.pose().pushMatrix();
      graphics.pose().translate(dx, dy);
      try {
         original.call(graphics, pipeline, sprite, x, y, width, height);
      } finally {
         graphics.pose().popMatrix();
      }
   }

}
