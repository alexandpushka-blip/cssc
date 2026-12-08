package tech.templar.ui;
import tech.templar.render.core.Color;
import tech.templar.render.BlurAware;
import tech.templar.render.CustomColor;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.HudIcons;
import tech.templar.render.RectColors;
import tech.templar.render.UiTextBatch;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.math.PositionDelta;
import tech.templar.util.render.Rects;
import tech.templar.util.text.Texts;

import net.minecraft.client.input.MouseButtonEvent;

public final class ComponentColorPicker implements BlurAware {
   public final ClickGui gui;

   public ComponentColorPicker(ClickGui gui) {
      this.gui = gui;
   }

   public void renderColorPicker(float screenWidth, float screenHeight) {
      if (this.gui.pickerSetting != null) {
         this.gui.pickerAnimation.update();
         float windowAlpha = (float)this.gui.pickerAnimation.getValue();
         if (windowAlpha <= 0.0F) {
            if (this.gui.pickerAnimation.getTarget() == 0.0) {
               this.gui.pickerSetting = null;
            }
         } else {
            if (this.gui.pickerAnimation.getTarget() == 1.0 && !this.gui.pickerSetting.isVisible()) {
               this.gui.closeColorPicker();
            }

            double mouseX = mc.mouseHandler.xpos();
            double mouseY = mc.mouseHandler.ypos();
            if (this.gui.pickerDragWindow) {
               this.gui.pickerX = Math.clamp((float)mouseX - this.gui.pickerDragOffX, 4.0F, screenWidth - 170.0F - 4.0F);
               this.gui.pickerY = Math.clamp((float)mouseY - this.gui.pickerDragOffY, 4.0F, screenHeight - 198.0F - 4.0F);
            }

            if (this.gui.pickerDragSv) {
               this.gui.updatePickerSv(mouseX, mouseY);
            }

            if (this.gui.pickerDragHue) {
               this.gui.updatePickerHue(mouseY);
            }

            float svX = this.gui.pickerX + 10.0F;
            float svY = this.gui.pickerY + 28.0F;
            float hueX = svX + 130.0F + 8.0F;
            float bottomY = svY + 130.0F + 8.0F;
            float randomButtonSize = 20.0F;
            float randomButtonX = this.gui.pickerX + 170.0F - randomButtonSize - 6.0F;
            float randomButtonY = this.gui.pickerY + 4.0F;
            boolean randomButtonVisible = false;
            int hueRgb = java.awt.Color.HSBtoRGB(this.gui.pickerHsb[0], 1.0F, 1.0F);
            Color.globalAlpha((float)this.gui.animation.getValue() * windowAlpha);
            Color white = AccentUtil.textureTint(255);

            try (Rects rects = new Rects()
                  .rectSizedColor(this.gui.pickerX - 1.0F, this.gui.pickerY - 1.0F, 170.0F + 2.0F, 198.0F + 2.0F, 11.0F, AccentUtil.surfaceLine(255.0))
                  .rectSizedColor(this.gui.pickerX, this.gui.pickerY, 170.0F, 198.0F, 10.0F, AccentUtil.bg(250.0))
                  .rectSizedColor(svX - 1.0F, svY - 1.0F, 130.0F + 2.0F, 130.0F + 2.0F, 7.0F, AccentUtil.surfaceLine(255.0))
                  .rectSizedColor(svX, svY, 130.0F, 130.0F, 6.0F, ClickGui.opaqueColor(hueRgb))
                  .rectSized(svX, svY, 130.0F, 130.0F, 6.0F, RectColors.horizontalGradient(white, AccentUtil.textureTint(0)))
                  .rectSized(svX, svY, 130.0F, 130.0F, 6.0F, RectColors.verticalGradient(AccentUtil.of(AccentUtil.BLACK, 0), AccentUtil.of(AccentUtil.BLACK, 255)))
                  .rectSizedColor(hueX - 1.0F, svY - 1.0F, 14.0F, 130.0F + 2.0F, 4.0F, AccentUtil.surfaceLine(255.0))) {
               float segmentHeight = 130.0F / 6.0F;

               for (int i = 0; i < 6; i++) {
                  rects.rectSized(
                     hueX,
                     svY + i * segmentHeight,
                     12.0F,
                     segmentHeight,
                     0.0F,
                     RectColors.verticalGradient(
                        ClickGui.opaqueColor(java.awt.Color.HSBtoRGB(i / 6.0F, 1.0F, 1.0F)),
                        ClickGui.opaqueColor(java.awt.Color.HSBtoRGB((i + 1) / 6.0F, 1.0F, 1.0F))
                     )
                  );
               }

               float svCursorX = Math.clamp(svX + this.gui.pickerHsb[1] * 130.0F, svX + 3.0F, svX + 130.0F - 3.0F);
               float svCursorY = Math.clamp(svY + (1.0F - this.gui.pickerHsb[2]) * 130.0F, svY + 3.0F, svY + 130.0F - 3.0F);
               float hueCursorY = Math.clamp(svY + this.gui.pickerHsb[0] * 130.0F, svY + 2.0F, svY + 130.0F - 2.0F);
               float buttonH = 24.0F;
               float buttonGap = 8.0F;
               float buttonW = (170.0F - 20.0F - buttonGap) / 2.0F;
               float copyBtnX = this.gui.pickerX + 10.0F;
               float pasteBtnX = copyBtnX + buttonW + buttonGap;
               boolean copyHover = PositionDelta.isHovered(mouseX, mouseY, copyBtnX, bottomY, buttonW, buttonH);
               boolean pasteHover = PositionDelta.isHovered(mouseX, mouseY, pasteBtnX, bottomY, buttonW, buttonH);
               this.gui.pickerCopyHover.animate(copyHover);
               this.gui.pickerPasteHover.animate(pasteHover);
               boolean randomHover = randomButtonVisible
                  && PositionDelta.isHovered(mouseX, mouseY, randomButtonX, randomButtonY, randomButtonSize, randomButtonSize);
               this.gui.pickerRandomHover.animate(randomHover);
               this.gui.pickerCopyHover.update();
               this.gui.pickerPasteHover.update();
               this.gui.pickerRandomHover.update();
               this.gui.pickerCopyFlash.update();
               if (randomHover) {
                  this.gui.wantCursor(221188, 6);
               }

               Color copyBase = Color.interpolateColors(AccentUtil.surface(255.0), AccentUtil.surfaceHover(255.0), this.gui.pickerCopyHover.getValue());
               Color copyColor = Color.interpolateColors(copyBase, AccentUtil.accent(255.0), this.gui.pickerCopyFlash.getValue());
               Color pasteColor = Color.interpolateColors(AccentUtil.surface(255.0), AccentUtil.surfaceHover(255.0), this.gui.pickerPasteHover.getValue());
               if (randomButtonVisible) {
                  rects.rectSizedColor(
                     randomButtonX,
                     randomButtonY,
                     randomButtonSize,
                     randomButtonSize,
                     6.0F,
                     Color.interpolateColors(AccentUtil.surface(255.0), AccentUtil.accentSurface(255.0), this.gui.pickerRandomHover.getValue())
                  );
               }

               rects.rectSizedColor(svCursorX - 4.5F, svCursorY - 4.5F, 9.0F, 9.0F, 4.5F, AccentUtil.darkBackground(220))
                  .rectSizedColor(svCursorX - 3.0F, svCursorY - 3.0F, 6.0F, 6.0F, 3.0F, white)
                  .rectSizedColor(hueX - 3.0F, hueCursorY - 3.0F, 18.0F, 6.0F, 3.0F, AccentUtil.darkBackground(220))
                  .rectSizedColor(hueX - 2.0F, hueCursorY - 2.0F, 16.0F, 4.0F, 2.0F, white)
                  .rectSizedColor(copyBtnX, bottomY, buttonW, buttonH, 7.0F, copyColor)
                  .rectSizedColor(pasteBtnX, bottomY, buttonW, buttonH, 7.0F, pasteColor)
                  .build()
                  .tryDraw()
                  .close();
               Font sfbold14 = FontRegistry.sfbold(14);
               Font icons16 = FontRegistry.icons(16);
               String copyText = this.gui.pickerCopyFlash.getValue() > 0.5 ? "OK" : "Copy";
               float copyLabelWidth = icons16.getTextWidth("\ue14d") + 3.0F + sfbold14.getTextWidth(copyText);
               float pasteLabelWidth = icons16.getTextWidth("\ue14f") + 3.0F + sfbold14.getTextWidth("Paste");
               float copyLabelX = copyBtnX + buttonW / 2.0F - copyLabelWidth / 2.0F;
               float pasteLabelX = pasteBtnX + buttonW / 2.0F - pasteLabelWidth / 2.0F;
               Color copyLabelColor = Color.interpolateColors(
                  AccentUtil.textSecondary(255.0), AccentUtil.textPrimary(255.0), this.gui.pickerCopyFlash.getValue()
               );
               PickerTitle pickerTitle = new PickerTitle(this.gui.pickerSetting.getName(), this.gui.pickerX + 10.0F, this.gui.pickerY + 8.0F)
                  .withColor(AccentUtil.textPrimary(255.0));
               if (randomButtonVisible) {
                  pickerTitle.withRightFade(randomButtonX - 5.0F - 14.0F, randomButtonX - 5.0F);
               }

               try (Texts pickerTexts = new Texts(sfbold14)
                     .text(pickerTitle)
                     .text(
                        new PickerTitle("\ue14d", copyLabelX, bottomY + buttonH / 2.0F - icons16.getTextHeight() / 2.0F)
                           .withFont(icons16)
                           .withColor(copyLabelColor)
                     )
                     .text(
                        new PickerTitle(
                              copyText, copyLabelX + icons16.getTextWidth("\ue14d") + 3.0F, bottomY + buttonH / 2.0F - sfbold14.getTextHeight() / 2.0F
                           )
                           .withColor(copyLabelColor)
                     )
                     .text(
                        new PickerTitle("\ue14f", pasteLabelX, bottomY + buttonH / 2.0F - icons16.getTextHeight() / 2.0F)
                           .withFont(icons16)
                           .withColor(AccentUtil.textSecondary(255.0))
                     )
                     .text(
                        new PickerTitle(
                              "Paste", pasteLabelX + icons16.getTextWidth("\ue14f") + 3.0F, bottomY + buttonH / 2.0F - sfbold14.getTextHeight() / 2.0F
                           )
                           .withColor(AccentUtil.textSecondary(255.0))
                     )) {
                  if (randomButtonVisible) {
                     pickerTexts.text(
                        new PickerTitle("\uf31e", randomButtonX + randomButtonSize / 2.0F, randomButtonY + 2.0F)
                           .withFont(icons16)
                           .withColor(Color.interpolateColors(AccentUtil.textSecondary(255.0), AccentUtil.accent(255.0), this.gui.pickerRandomHover.getValue()))
                           .centered()
                     );
                  }

                  pickerTexts.build().tryDraw().close();
                  Color.globalAlpha(1.0F);
               }
            }
         }
      }
   }

   public void openColorPicker(CustomColor setting, float mouseX, float mouseY) {
       this.gui.pickerSetting = setting;
       int color = setting.getValue();
       this.gui.pickerHsb = java.awt.Color.RGBtoHSB(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, null);
      float screenWidth = this.gui.guiScreenWidth();
      float screenHeight = this.gui.guiScreenHeight();
      this.gui.pickerX = Math.clamp(mouseX + 16.0F, 4.0F, screenWidth - 170.0F - 4.0F);
      this.gui.pickerY = Math.clamp(mouseY - 198.0F / 2.0F, 4.0F, screenHeight - 198.0F - 4.0F);
      this.gui.pickerAnimation.animate(1.0);
   }

   public void closeColorPicker() {
       this.gui.pickerAnimation.animate(0.0);
      this.gui.pickerDragWindow = false;
      this.gui.pickerDragSv = false;
      this.gui.pickerDragHue = false;
   }

   public void updatePickerSv(double mouseX, double mouseY) {
       this.gui.pickerHsb[1] = Math.clamp((float)(mouseX - (this.gui.pickerX + 10.0F)) / 130.0F, 0.0F, 1.0F);
      this.gui.pickerHsb[2] = 1.0F - Math.clamp((float)(mouseY - (this.gui.pickerY + 28.0F)) / 130.0F, 0.0F, 1.0F);
      this.gui.applyPickerColor();
   }

   public void updatePickerHue(double mouseY) {
      this.gui.pickerHsb[0] = Math.clamp((float)(mouseY - (this.gui.pickerY + 28.0F)) / 130.0F, 0.0F, 1.0F);
      this.gui.applyPickerColor();
   }

   public void applyPickerColor() {
       if (this.gui.pickerSetting != null) {
           int rgb = java.awt.Color.HSBtoRGB(this.gui.pickerHsb[0], this.gui.pickerHsb[1], this.gui.pickerHsb[2]) & 16777215;
           this.gui.pickerSetting.setValue(this.gui.pickerSetting.getValue() & 0xFF000000 | rgb);
        }
    }

   public boolean mouseClicked(MouseButtonEvent event, double mouseX, double mouseY) {
      if (this.gui.pickerSetting != null && this.gui.pickerAnimation.getTarget() == 1.0 && this.gui.pickerAnimation.getValue() > 0.0) {
         float svX = this.gui.pickerX + 10.0F;
         float svY = this.gui.pickerY + 28.0F;
         float hueX = svX + 130.0F + 8.0F;
          if (event.button() == 0) {
             if (PositionDelta.isHovered(mouseX, mouseY, svX - 2.0F, svY - 2.0F, 130.0F + 4.0F, 130.0F + 4.0F)) {
                this.gui.pickerDragSv = true;
                this.gui.updatePickerSv(mouseX, mouseY);
                return true;
             }

             if (PositionDelta.isHovered(mouseX, mouseY, hueX - 2.0F, svY - 2.0F, 16.0F, 130.0F + 4.0F)) {
               this.gui.pickerDragHue = true;
               this.gui.updatePickerHue(mouseY);
               return true;
            }

            float bottomY = svY + 130.0F + 8.0F;
            float buttonW = (170.0F - 20.0F - 8.0F) / 2.0F;
            float copyBtnX = this.gui.pickerX + 10.0F;
            float pasteBtnX = copyBtnX + buttonW + 8.0F;
            if (PositionDelta.isHovered(mouseX, mouseY, copyBtnX, bottomY, buttonW, 24.0F)) {
               int rgb = java.awt.Color.HSBtoRGB(this.gui.pickerHsb[0], this.gui.pickerHsb[1], this.gui.pickerHsb[2]) & 16777215;
               mc.keyboardHandler.setClipboard(String.format("#%06X", rgb));
               this.gui.pickerCopyFlash.setValue(1.0);
               this.gui.pickerCopyFlash.animate(0.0);
               return true;
            }

            if (PositionDelta.isHovered(mouseX, mouseY, pasteBtnX, bottomY, buttonW, 24.0F)) {
               Integer parsed = ClickGui.parseHexColor(mc.keyboardHandler.getClipboard());
               if (parsed != null) {
                  int color = parsed;
                  this.gui.pickerHsb = java.awt.Color.RGBtoHSB(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, null);
                  this.gui.applyPickerColor();
               }

               return true;
            }

            if (PositionDelta.isHovered(mouseX, mouseY, this.gui.pickerX, this.gui.pickerY, 170.0F, 28.0F)) {
               this.gui.pickerDragWindow = true;
               this.gui.pickerDragOffX = (float)(mouseX - this.gui.pickerX);
               this.gui.pickerDragOffY = (float)(mouseY - this.gui.pickerY);
               return true;
            }
         }

         if (PositionDelta.isHovered(mouseX, mouseY, this.gui.pickerX, this.gui.pickerY, 170.0F, 198.0F)) {
            return true;
         }

         this.gui.closeColorPicker();
         return true;
      } else {
         return false;
      }
   }

}
