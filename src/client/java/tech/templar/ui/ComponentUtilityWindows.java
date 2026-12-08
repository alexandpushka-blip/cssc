package tech.templar.ui;

import tech.templar.util.text.ClientText;
import tech.templar.base.module.Category;
import tech.templar.render.core.Color;
import tech.templar.render.BlurAware;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.Animation;
import tech.templar.util.math.PositionDelta;
import tech.templar.util.render.Rects;
import tech.templar.util.text.Texts;

import net.minecraft.client.input.MouseButtonEvent;

public final class ComponentUtilityWindows implements BlurAware {
   public final ClickGui gui;

   public ComponentUtilityWindows(ClickGui gui) {
      this.gui = gui;
   }

   public void renderSwapWindow(float screenWidth, float screenHeight) {
      float reveal = (float)this.gui.swapWindowAnimation.getValue();
      if (!(reveal <= 0.001F)) {
         float modalX = screenWidth / 2.0F - 260.0F / 2.0F + 10.0F;
         float modalY = screenHeight / 2.0F - 94.0F / 2.0F;
         float alpha = (float)this.gui.animation.getValue() * reveal;
         float closeSize = 21.0F;
         float closeX = modalX + 260.0F - closeSize - 12.0F;
         float closeY = modalY + 10.0F;
         float rowX = modalX + 10.0F;
         float rowY = modalY + 55.0F;
         float gap = 6.0F;
         float rowHeight = 26.0F;
         float buttonWidth = (260.0F - 20.0F - gap * (ClickGui.SWAP_MODES.length - 1)) / ClickGui.SWAP_MODES.length;
         double mouseX = mc.mouseHandler.xpos();
         double mouseY = mc.mouseHandler.ypos();
         boolean closeHovered = this.gui.swapWindowOpen
            && PositionDelta.isHovered(mouseX, mouseY, closeX + 2.0F, closeY - 2.0F, closeSize, closeSize + 4.0F);
         this.gui.wantCursor(221185, 10);
         this.gui.swapCloseAnimation.animate(closeHovered);
         this.gui.swapCloseAnimation.update();

         try (
            Rects rects = new Rects()
               .rectSizedColor(0.0F, 0.0F, screenWidth, screenHeight, 0.0F, ClickGui.withAlpha(AccentUtil.backdrop(95), alpha))
               .rectSizedColor(modalX, modalY, 260.0F, 94.0F, 12.0F, ClickGui.withAlpha(AccentUtil.bg(248.0), alpha));
            Texts texts = new Texts(FontRegistry.sfbold(14));
         ) {
            Font font = FontRegistry.sfbold(14);

            for (int i = 0; i < ClickGui.SWAP_MODES.length; i++) {
               String mode = ClickGui.SWAP_MODES[i];
               float buttonX = rowX + i * (buttonWidth + gap);
               boolean hovered = this.gui.swapWindowOpen && PositionDelta.isHovered(mouseX, mouseY, buttonX, rowY, buttonWidth, rowHeight);
               boolean selected = swapManager.getSwapMode().is(mode);
               this.gui.swapModeAnimations[i].animate(hovered || selected);
               this.gui.swapModeAnimations[i].update();
               if (hovered) {
                  this.gui.wantCursor(221188, 11);
               }

               double progress = this.gui.swapModeAnimations[i].getValue();
               Color background = ClickGui.withAlpha(Color.interpolateColors(AccentUtil.surface(255.0), AccentUtil.accent(255.0), progress), alpha);
               Color label = ClickGui.withAlpha(Color.interpolateColors(AccentUtil.textSecondary(255.0), AccentUtil.textOnAccent(255.0), progress), alpha);
               rects.rectSizedColor(buttonX, rowY, buttonWidth, rowHeight, 7.0F, background);
               texts.text(new PickerTitle(mode, buttonX + buttonWidth / 2.0F - font.getTextWidth(mode) / 2.0F, rowY + 4.0F).withFont(font).withColor(label));
            }

            if (closeHovered) {
               this.gui.wantCursor(221188, 11);
            }

            Color closeColor = ClickGui.withAlpha(
               Color.interpolateColors(AccentUtil.textMuted(255.0), AccentUtil.accentText(255.0), this.gui.swapCloseAnimation.getValue()), alpha
            );
            texts.text(
                  new PickerTitle("\ue8d4", modalX + 10.0F, modalY + 6.0F)
                     .withFont(FontRegistry.icons(16))
                     .withColor(ClickGui.withAlpha(AccentUtil.accentText(255.0), alpha))
               )
               .text(new PickerTitle(ClientText.label("Свапы"), modalX + 32.0F, modalY + 7.0F).withFont(font).withColor(ClickGui.withAlpha(AccentUtil.textPrimary(255.0), alpha)))
               .text(
                  new PickerTitle(ClientText.label("Режим свапов"), modalX + 10.0F, modalY + 25.0F)
                     .withFont(FontRegistry.sfbold(12))
                     .withColor(ClickGui.withAlpha(AccentUtil.textMuted(255.0), alpha))
                     .withRightFade(closeX - 4.0F - 14.0F, closeX - 4.0F)
               )
               .text(new PickerTitle("\ue5cd", closeX + 4.0F, closeY).withFont(FontRegistry.icons(18)).withColor(closeColor));
            rects.build().tryDraw().close();
            texts.build().tryDraw().close();
         }
      }
   }

   public void renderRandomizerWindow(float screenWidth, float screenHeight) {
      float reveal = (float)this.gui.randomizerWindowAnimation.getValue();
      if (!(reveal <= 0.001F)) {
         float modalX = screenWidth / 2.0F - 392.0F / 2.0F + 10.0F;
         float modalY = screenHeight / 2.0F - 163.0F / 2.0F;
         float alpha = (float)this.gui.animation.getValue() * reveal;
         float closeSize = 21.0F;
         float closeX = modalX + 392.0F - closeSize - 12.0F;
         float closeY = modalY + 10.0F;
         float rowX = modalX + 10.0F;
         float rowY = modalY + 52.0F;
         float rowHeight = 27.0F;
         float rowGap = 5.0F;
         float categoryWidth = (392.0F - 20.0F - rowGap * (ClickGui.RANDOMIZER_CATEGORIES.length - 1)) / ClickGui.RANDOMIZER_CATEGORIES.length;
         float sensibleX = modalX + 10.0F;
         float sensibleY = rowY + rowHeight + 7.0F;
         float sensibleWidth = 392.0F - 20.0F;
         float sensibleHeight = 27.0F;
         float runX = modalX + 10.0F;
         float runY = modalY + 163.0F - 38.0F;
         float runWidth = 392.0F - 20.0F;
         float runHeight = 28.0F;
         double mouseX = mc.mouseHandler.xpos();
         double mouseY = mc.mouseHandler.ypos();
         boolean closeHovered = this.gui.randomizerWindowOpen
            && PositionDelta.isHovered(mouseX, mouseY, closeX + 2.0F, closeY - 2.0F, closeSize, closeSize + 4.0F);
         boolean canRun = !this.gui.randomizerCategories.isEmpty();
         boolean runHovered = this.gui.randomizerWindowOpen && canRun && PositionDelta.isHovered(mouseX, mouseY, runX, runY, runWidth, runHeight);
         boolean sensibleHovered = this.gui.randomizerWindowOpen
            && PositionDelta.isHovered(mouseX, mouseY, sensibleX, sensibleY, sensibleWidth, sensibleHeight);
         this.gui.wantCursor(221185, 10);
         this.gui.randomizerCloseAnimation.animate(closeHovered);
         this.gui.randomizerCloseAnimation.update();
         this.gui.randomizerRunAnimation.animate(runHovered);
         this.gui.randomizerRunAnimation.update();
         this.gui.randomizerSensibleAnimation.animate(sensibleHovered);
         this.gui.randomizerSensibleAnimation.update();

         try (
            Rects rects = new Rects()
               .rectSizedColor(0.0F, 0.0F, screenWidth, screenHeight, 0.0F, ClickGui.withAlpha(AccentUtil.backdrop(95), alpha))
               .rectSizedColor(modalX, modalY, 392.0F, 163.0F, 12.0F, ClickGui.withAlpha(AccentUtil.bg(248.0), alpha));
            Texts texts = new Texts(FontRegistry.sfbold(14));
         ) {
            Font font = FontRegistry.sfbold(14);
            Font smallFont = FontRegistry.sfbold(12);
            Font checkboxFont = FontRegistry.icons(15);

            for (int i = 0; i < ClickGui.RANDOMIZER_CATEGORIES.length; i++) {
               Category category = ClickGui.RANDOMIZER_CATEGORIES[i];
               float currentX = rowX + i * (categoryWidth + rowGap);
               boolean hovered = this.gui.randomizerWindowOpen && PositionDelta.isHovered(mouseX, mouseY, currentX, rowY, categoryWidth, rowHeight);
               boolean selected = this.gui.randomizerCategories.contains(category);
               Animation categoryAnimation = this.gui.randomizerCategoryAnimations.get(category);
               categoryAnimation.animate(hovered);
               categoryAnimation.update();
               if (hovered) {
                  this.gui.wantCursor(221188, 11);
               }

               Color chipColor = selected
                  ? Color.interpolateColors(AccentUtil.accent(255.0), AccentUtil.accentSoft(255.0), categoryAnimation.getValue())
                  : Color.interpolateColors(AccentUtil.surface(255.0), AccentUtil.surface2(255.0), categoryAnimation.getValue());
               Color labelColor = selected ? AccentUtil.textOnAccent(255.0) : AccentUtil.textSecondary(255.0);
               String label = category.name();
               rects.rectSizedColor(currentX, rowY, categoryWidth, rowHeight, 7.0F, ClickGui.withAlpha(chipColor, alpha));
               texts.text(
                  new PickerTitle(label, currentX + categoryWidth / 2.0F - smallFont.getTextWidth(label) / 2.0F, rowY + 5.0F)
                     .withFont(smallFont)
                     .withColor(ClickGui.withAlpha(labelColor, alpha))
               );
            }

            Color sensibleBackground = Color.interpolateColors(
               this.gui.randomizerSensible ? AccentUtil.accentSurface(255.0) : AccentUtil.surface(255.0),
               this.gui.randomizerSensible ? AccentUtil.accentDim(255.0) : AccentUtil.surface2(255.0),
               this.gui.randomizerSensibleAnimation.getValue()
            );
            Color sensibleCheckbox = this.gui.randomizerSensible ? AccentUtil.accent(255.0) : AccentUtil.surface2(255.0);
            float checkboxX = sensibleX + 7.0F;
            float checkboxY = sensibleY + 5.5F;
            rects.rectSizedColor(sensibleX, sensibleY, sensibleWidth, sensibleHeight, 7.0F, ClickGui.withAlpha(sensibleBackground, alpha))
               .rectSizedColor(checkboxX, checkboxY, 16.0F, 16.0F, 5.0F, ClickGui.withAlpha(sensibleCheckbox, alpha));
            texts.text(
               new PickerTitle(ClientText.label("Адекватность"), sensibleX + 32.0F, sensibleY + 5.0F)
                  .withFont(smallFont)
                  .withColor(ClickGui.withAlpha(AccentUtil.textPrimary(255.0), alpha))
            );
            if (this.gui.randomizerSensible) {
               texts.text(
                  new PickerTitle("\ue5ca", checkboxX + 8.0F, checkboxY + 1.0F)
                     .withFont(checkboxFont)
                     .withColor(ClickGui.withAlpha(AccentUtil.textOnAccent(255.0), alpha))
                     .centered()
               );
            }

            if (sensibleHovered) {
               this.gui.wantCursor(221188, 11);
            }

            Color runBackground;
            Color runLabel;
            if (canRun) {
               runBackground = Color.interpolateColors(AccentUtil.accentDim(255.0), AccentUtil.accent(255.0), this.gui.randomizerRunAnimation.getValue());
               runLabel = AccentUtil.textOn(runBackground, 255.0);
            } else {
               runBackground = AccentUtil.surface(255.0);
               runLabel = AccentUtil.textMuted(255.0);
            }

            rects.rectSizedColor(runX, runY, runWidth, runHeight, 7.0F, ClickGui.withAlpha(runBackground, alpha));
            if (closeHovered || runHovered || sensibleHovered) {
               this.gui.wantCursor(221188, 11);
            }

            Color closeColor = Color.interpolateColors(AccentUtil.textMuted(255.0), AccentUtil.accentText(255.0), this.gui.randomizerCloseAnimation.getValue());
            String subtitle = this.gui.lastRandomizedSettings >= 0 ? ClientText.label("Изменено настроек: ") + this.gui.lastRandomizedSettings : ClientText.label("Категории модулей");
            String runLabelText = !canRun ? ClientText.label("Выберите категории") : (this.gui.randomizerSensible ? ClientText.label("Создать хороший пресет") : ClientText.label("Рандомизировать"));
            texts.text(
                  new PickerTitle("\uf31e", modalX + 10.0F, modalY + 6.0F)
                     .withFont(FontRegistry.icons(16))
                     .withColor(ClickGui.withAlpha(AccentUtil.accentText(255.0), alpha))
               )
               .text(
                  new PickerTitle(ClientText.label("Рандомайзер"), modalX + 32.0F, modalY + 7.0F)
                     .withFont(font)
                     .withColor(ClickGui.withAlpha(AccentUtil.textPrimary(255.0), alpha))
               )
               .text(
                  new PickerTitle(subtitle, modalX + 10.0F, modalY + 25.0F)
                     .withFont(smallFont)
                     .withColor(ClickGui.withAlpha(AccentUtil.textMuted(255.0), alpha))
                     .withRightFade(closeX - 4.0F - 14.0F, closeX - 4.0F)
               )
               .text(new PickerTitle("\ue5cd", closeX + 4.0F, closeY).withFont(FontRegistry.icons(18)).withColor(ClickGui.withAlpha(closeColor, alpha)))
               .text(
                  new PickerTitle(runLabelText, runX + runWidth / 2.0F - font.getTextWidth(runLabelText) / 2.0F, runY + 5.0F)
                     .withFont(font)
                     .withColor(ClickGui.withAlpha(runLabel, alpha))
               );
            rects.build().tryDraw().close();
            texts.build().tryDraw().close();
         }
      }
   }

   public boolean clickRandomizer(MouseButtonEvent event, double mouseX, double mouseY) {
      if (!(this.gui.randomizerWindowAnimation.getValue() > 0.001F)) {
         return false;
      }

      float screenWidth = this.gui.guiScreenWidth();
      float screenHeight = this.gui.guiScreenHeight();
      float modalX = screenWidth / 2.0F - 392.0F / 2.0F + 10.0F;
      float modalY = screenHeight / 2.0F - 163.0F / 2.0F;
      float closeSize = 21.0F;
      float closeX = modalX + 392.0F - closeSize - 12.0F;
      float closeY = modalY + 10.0F;
      float rowX = modalX + 10.0F;
      float rowY = modalY + 52.0F;
      float rowHeight = 27.0F;
      float rowGap = 5.0F;
      float categoryWidth = (392.0F - 20.0F - rowGap * (ClickGui.RANDOMIZER_CATEGORIES.length - 1)) / ClickGui.RANDOMIZER_CATEGORIES.length;
      float sensibleX = modalX + 10.0F;
      float sensibleY = rowY + rowHeight + 7.0F;
      float sensibleWidth = 392.0F - 20.0F;
      float sensibleHeight = 27.0F;
      float runX = modalX + 10.0F;
      float runY = modalY + 163.0F - 38.0F;
      float runWidth = 392.0F - 20.0F;
      float runHeight = 28.0F;
      if (event.button() == 0 && this.gui.randomizerWindowOpen) {
         if (PositionDelta.isHovered(mouseX, mouseY, closeX + 2.0F, closeY - 2.0F, closeSize, closeSize + 4.0F)) {
            this.gui.closeRandomizerWindow();
            return true;
         }

         for (int i = 0; i < ClickGui.RANDOMIZER_CATEGORIES.length; i++) {
            float currentX = rowX + i * (categoryWidth + rowGap);
            if (PositionDelta.isHovered(mouseX, mouseY, currentX, rowY, categoryWidth, rowHeight)) {
               Category category = ClickGui.RANDOMIZER_CATEGORIES[i];
               if (!this.gui.randomizerCategories.remove(category)) {
                  this.gui.randomizerCategories.add(category);
               }

               this.gui.lastRandomizedSettings = -1;
               return true;
            }
         }

         if (PositionDelta.isHovered(mouseX, mouseY, sensibleX, sensibleY, sensibleWidth, sensibleHeight)) {
            this.gui.randomizerSensible = !this.gui.randomizerSensible;
            this.gui.lastRandomizedSettings = -1;
            return true;
         }

         if (!this.gui.randomizerCategories.isEmpty() && PositionDelta.isHovered(mouseX, mouseY, runX, runY, runWidth, runHeight)) {
            this.gui.randomizeSelectedSettings();
            return true;
         }

         if (!PositionDelta.isHovered(mouseX, mouseY, modalX, modalY, 392.0F, 163.0F)) {
            this.gui.closeRandomizerWindow();
            return true;
         }
      }

      return true;
   }

   public boolean clickSwap(MouseButtonEvent event, double mouseX, double mouseY) {
      if (!(this.gui.swapWindowAnimation.getValue() > 0.001F)) {
         return false;
      }

      float screenWidth = this.gui.guiScreenWidth();
      float screenHeight = this.gui.guiScreenHeight();
      float modalX = screenWidth / 2.0F - 260.0F / 2.0F + 10.0F;
      float modalY = screenHeight / 2.0F - 94.0F / 2.0F;
      float closeSize = 21.0F;
      float closeX = modalX + 260.0F - closeSize - 12.0F;
      float closeY = modalY + 10.0F;
      float rowX = modalX + 10.0F;
      float rowY = modalY + 55.0F;
      float gap = 6.0F;
      float rowHeight = 26.0F;
      float buttonWidth = (260.0F - 20.0F - gap * (ClickGui.SWAP_MODES.length - 1)) / ClickGui.SWAP_MODES.length;
      if (event.button() == 0 && this.gui.swapWindowOpen) {
         if (PositionDelta.isHovered(mouseX, mouseY, closeX + 2.0F, closeY - 2.0F, closeSize, closeSize + 4.0F)) {
            this.gui.closeSwapWindow();
            return true;
         }

         for (int i = 0; i < ClickGui.SWAP_MODES.length; i++) {
            float buttonX = rowX + i * (buttonWidth + gap);
            if (PositionDelta.isHovered(mouseX, mouseY, buttonX, rowY, buttonWidth, rowHeight)) {
               swapManager.getSwapMode().setValue(ClickGui.SWAP_MODES[i]);
               return true;
            }
         }

         if (!PositionDelta.isHovered(mouseX, mouseY, modalX, modalY, 260.0F, 94.0F)) {
            this.gui.closeSwapWindow();
            return true;
         }
      }

      return true;
   }
}
