package tech.templar.base.setting;
import tech.templar.util.text.ClientText;
import tech.templar.render.core.Color;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.setting.Setting;
import tech.templar.base.setting.Size;
import tech.templar.base.setting.Targets;
import tech.templar.base.setting.Value;
import tech.templar.render.BlurAware;
import tech.templar.render.CustomColor;
import tech.templar.render.Font;
import tech.templar.render.RectColors;
import tech.templar.ui.ClickGui;
import tech.templar.ui.PickerTitle;
import tech.templar.ui.SetGuiPassUtil;
import tech.templar.ui.SubmitRemoveButtonUtil;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.Animation;
import tech.templar.util.combat.Arrow;
import tech.templar.util.math.Easing;
import tech.templar.util.ui.Entry;
import tech.templar.util.ui.Message;
import tech.templar.util.io.OpenLoader;
import tech.templar.util.math.PositionDelta;
import tech.templar.util.render.Rects;
import tech.templar.util.player.SwapKey;
import tech.templar.util.text.Texts;

import java.util.IdentityHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.world.item.ItemStack;

public final class SettingsRenderer implements BlurAware {
   public final ClickGui gui;

   public SettingsRenderer(ClickGui gui) {
      this.gui = gui;
   }

   public void render(
      java.util.Map.Entry<Module, Animation> module,
      float expansionProgress,
      float fullSettingHeight,
      float y,
      float modulesAlpha,
      float screenHeight,
      float height,
      float x,
      float categoryWidth,
      float width,
      Font sfbold14,
      Font sfbold13,
      Font icons19,
      float screenWidth,
      Rects moduleRects,
      Texts moduleText
   ) {
      float ySettings = 33.0F;

      for (Setting<?> setting : module.getKey().getSettings()) {
         if (setting.isVisible()) {
            float settingWave = ClickGui.settingRevealProgress(expansionProgress, ySettings - 25.5F, fullSettingHeight);
            float waveMotion = 1.0F - (float)Math.pow(1.0F - settingWave, 4.0);
            float waveY = y + (1.0F - waveMotion) * 4.0F;
            Color.globalAlpha(modulesAlpha * settingWave);
            if (setting instanceof Glow checkbox) {
               if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                  ySettings += 26.0F;
                  continue;
               }

               Color colorBackgroundSquare = Color.interpolateColors(AccentUtil.surface2(255.0), AccentUtil.accent(255.0), checkbox.getAnimation().getValue());
               Color colorCircleSquare = AccentUtil.textOnAccent(255.0 * checkbox.getAnimation().getValue());
               Color colorLine2 = AccentUtil.surfaceLine(255.0 * (1.0 - checkbox.getAnimation().getValue()));
               float labelX = x + categoryWidth + 50.0F;
               float toggleX = x + categoryWidth + 37.0F + width / 2.0F - categoryWidth + 42.0F - 25.0F;
               float labelMax = Math.max(24.0F, toggleX - labelX - 8.0F);
               this.gui
                  .drawSettingLabel(
                     moduleText,
                     sfbold14,
                     ClickGui.revealedSettingText(checkbox.getDisplayName(), settingWave),
                     labelX,
                     waveY + 69.0F + ySettings,
                     labelMax,
                     AccentUtil.textSecondary(255.0)
                  );
               moduleRects.rectSizedColor(toggleX, waveY + 69.0F + ySettings, 16.0F, 16.0F, 4.5F, colorLine2)
                  .rectSizedColor(toggleX + 1.0F, waveY + 70.0F + ySettings, 14.0F, 14.0F, 4.0F, colorBackgroundSquare)
                  .rectSizedColor(toggleX + 6.5F, waveY + 75.5F + ySettings, 3.0F, 3.0F, 2.0F, colorCircleSquare);
               if (PositionDelta.isHovered(
                  mc.mouseHandler.xpos(),
                  mc.mouseHandler.ypos(),
                  x + categoryWidth + 39.0F,
                  waveY + 69.0F + ySettings,
                  width / 2.0F - categoryWidth + 42.0F,
                  16.0F
               )) {
                  this.gui.wantCursor(221188, 1);
               }

               ySettings += 26.0F;
            }

            if (setting instanceof CustomColor colorSetting) {
               if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                  ySettings += 28.0F;
                  continue;
               }

               boolean pickerOpen = this.gui.pickerSetting == colorSetting && this.gui.pickerAnimation.getTarget() == 1.0;
               Color swatchRing = pickerOpen ? AccentUtil.accent(255.0) : AccentUtil.surfaceLine(255.0);
               float swatchX = x + categoryWidth + 37.0F + width / 2.0F - categoryWidth + 42.0F - 25.0F;
               float labelX = x + categoryWidth + 50.0F;
               float labelMax = Math.max(24.0F, swatchX - labelX - 8.0F);
               this.gui
                  .drawSettingLabel(
                     moduleText,
                     sfbold14,
                     ClickGui.revealedSettingText(colorSetting.getDisplayName(), settingWave),
                     labelX,
                     waveY + 69.0F + ySettings,
                     labelMax,
                     AccentUtil.textSecondary(255.0)
                  );
               moduleRects.rectSizedColor(swatchX, waveY + 69.0F + ySettings, 16.0F, 16.0F, 4.5F, swatchRing)
                  .rectSizedColor(swatchX + 1.0F, waveY + 70.0F + ySettings, 14.0F, 14.0F, 4.0F, ClickGui.opaqueColor(colorSetting.getValue()));
               if (PositionDelta.isHovered(mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), swatchX - 2.0F, waveY + 67.0F + ySettings, 20.0F, 20.0F)) {
                  this.gui.wantCursor(221188, 1);
               }

               ySettings += 28.0F;
            }

            if (setting instanceof Message stringSetting) {
               if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                  ySettings += 50.0F;
                  continue;
               }

               float fieldX = x + categoryWidth + 50.0F;
               float fieldY = waveY + 88.0F + ySettings;
               float fieldWidth = width / 2.0F - categoryWidth + 20.0F;
               boolean focused = this.gui.editingString == stringSetting;
               boolean hovered = PositionDelta.isHovered(mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), fieldX, fieldY, fieldWidth, 22.0F);
               moduleText.text(
                  new PickerTitle(ClickGui.revealedSettingText(stringSetting.getDisplayName(), settingWave), fieldX, waveY + 69.0F + ySettings)
                     .withColor(AccentUtil.textSecondary(255.0))
               );
               moduleRects.rectSizedColor(fieldX, fieldY, fieldWidth, 22.0F, 5.0F, focused ? AccentUtil.accent(255.0) : AccentUtil.surfaceLine(255.0))
                  .rectSizedColor(fieldX + 1.0F, fieldY + 1.0F, fieldWidth - 2.0F, 20.0F, 4.0F, AccentUtil.surface(255.0));
               String raw = stringSetting.getValue() == null ? "" : stringSetting.getValue();
               boolean placeholder = raw.isEmpty() && !focused;
               String caret = focused && System.currentTimeMillis() / 500L % 2L == 0L ? "|" : "";
               String shown = placeholder ? ClientText.label(stringSetting.getPlaceholder()) : raw + caret;
               shown = ClickGui.fitTextFromEnd(sfbold13, shown, fieldWidth - 10.0F);
               moduleText.text(
                  new PickerTitle(shown, fieldX + 5.0F, fieldY + 4.0F)
                     .withFont(sfbold13)
                     .withColor(placeholder ? AccentUtil.textMuted(255.0) : AccentUtil.textPrimary(255.0))
               );
               if (hovered) {
                  this.gui.wantCursor(221186, 2);
               }

               ySettings += 50.0F;
            }

            if (setting instanceof Size slider) {
               if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                  ySettings += 39.0F;
                  continue;
               }

               slider.getDragAnim().animate(slider.getValue().floatValue());
               slider.getDragAnim().update();
               slider.getPopAnimation().animate(this.gui.dragging == slider);
               slider.getPopAnimation().update();
               boolean editingThis = this.gui.editingSlider == slider;
               String valueStr = editingThis
                  ? this.gui.sliderInput + (System.currentTimeMillis() / 500L % 2L == 0L ? "|" : "")
                  : String.valueOf(this.gui.round(slider.getValue(), 2));
               float valueX = x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F - sfbold14.getTextWidth(valueStr);
               float labelX = x + categoryWidth + 50.0F;
               float labelMax = Math.max(24.0F, valueX - labelX - 8.0F);
               this.gui
                  .drawSettingLabel(
                     moduleText,
                     sfbold14,
                     ClickGui.revealedSettingText(slider.getDisplayName(), settingWave),
                     labelX,
                     waveY + 69.0F + ySettings,
                     labelMax,
                     AccentUtil.textSecondary(255.0)
                  );
               moduleText.text(new PickerTitle(valueStr, valueX, waveY + 69.0F + ySettings).withColor(AccentUtil.accent(255.0)));
               float range = slider.getMax() - slider.getMin();
               float current = (float)(slider.getDragAnim().getValue() - slider.getMin());
               float fillWidth = Math.clamp(current / range * (width / 2.0F - categoryWidth + 14.0F), 0.0F, width / 2.0F - categoryWidth + 14.0F);
               moduleRects.rectSizedColor(
                     x + categoryWidth + 50.0F, waveY + 94.0F + ySettings, width / 2.0F - categoryWidth + 20.0F, 2.0F, 1.0F, AccentUtil.surface(255.0)
                  )
                  .rectSized(
                     x + categoryWidth + 50.0F,
                     waveY + 94.0F + ySettings,
                     fillWidth,
                     2.0F,
                     1.0F,
                     RectColors.horizontalGradient(AccentUtil.accent(255.0), AccentUtil.accentSoft(255.0))
                  )
                  .rectSizedColor(
                     x + categoryWidth + 48.0F + fillWidth,
                     (float)(waveY + 90.0F + ySettings + slider.getPopAnimation().getValue() * 2.0),
                     10.0F,
                     (float)(10.0 - slider.getPopAnimation().getValue() * 4.0),
                     5.0F,
                     AccentUtil.accentSoft(255.0)
                  );
               if (PositionDelta.isHovered(
                     mc.mouseHandler.xpos(),
                     mc.mouseHandler.ypos(),
                     x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F - 55.0F,
                     waveY + 66.0F + ySettings,
                     57.0F,
                     16.0F
                  )
                  || PositionDelta.isHovered(
                     mc.mouseHandler.xpos(),
                     mc.mouseHandler.ypos(),
                     x + categoryWidth + 50.0F,
                     waveY + 84.0F + ySettings,
                     width / 2.0F - categoryWidth + 20.0F,
                     22.0F
                  )) {
                  this.gui.wantCursor(221188, 1);
               }

               if (this.gui.dragging != null && this.gui.dragging == slider) {
                  float range2 = this.gui.dragging.getMax() - this.gui.dragging.getMin();
                  float diff = (float)Math.clamp(mc.mouseHandler.xpos() - (x + categoryWidth + 50.0F), 0.0, width / 2.0F - categoryWidth + 20.0F);
                  float value = this.gui.dragging.getMin() + diff / (width / 2.0F - categoryWidth + 20.0F) * range2;
                  value = Math.round(value / this.gui.dragging.getIncrement()) * this.gui.dragging.getIncrement();
                  this.gui.dragging.setValue(value);
                  slider.getDragAnim().animate(value);
               }

               ySettings += 39.0F;
            }

            if (setting instanceof ColorMode mode) {
               float checkX = x;
               float checkY = y;
               float settHeight = 0.0F;

               for (Value modik : mode.getValues()) {
                  float valueWidth = sfbold13.getTextWidth(modik.getDisplayName());
                  if (checkX + categoryWidth + 50.0F + valueWidth > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F) {
                     checkX = x;
                     checkY += 23.0F;
                  }

                  checkX += valueWidth + 13.0F;
               }

               settHeight += checkY - y + 52.0F;
               if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings + settHeight < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                  ySettings += checkY - y + 52.0F;
                  continue;
               }

               moduleText.text(
                  new PickerTitle(ClickGui.revealedSettingText(mode.getDisplayName(), settingWave), x + categoryWidth + 50.0F, waveY + 69.0F + ySettings)
                     .withColor(AccentUtil.textSecondary(255.0))
               );
               float xMode = x;
               float yMode = waveY;

               for (Value modik : mode.getValues()) {
                  modik.getAnimation().animate(mode.getValue().equals(modik.getValue()));
                  modik.getAnimation().update();
                  Color colorMode = Color.interpolateColors(AccentUtil.surface(255.0), AccentUtil.accent(255.0), modik.getAnimation().getValue());
                  Color colorText = Color.interpolateColors(AccentUtil.textSecondary(255.0), AccentUtil.textOnAccent(255.0), modik.getAnimation().getValue());
                  float valueWidth = sfbold13.getTextWidth(modik.getDisplayName());
                  if (xMode + categoryWidth + 50.0F + valueWidth > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F) {
                     xMode = x;
                     yMode += 23.0F;
                  }

                  float popMode = this.gui.modeClickScale(modik);
                  float popW = 8.0F + valueWidth;
                  float popH = 18.0F;
                  moduleRects.rectSizedColor(
                     xMode + categoryWidth + 50.0F + (8.0F + valueWidth - popW) / 2.0F,
                     yMode + 92.0F + ySettings + (18.0F - popH) / 2.0F,
                     popW,
                     popH,
                     5.0F,
                     colorMode
                  );
                  moduleText.text(
                     new PickerTitle(ClickGui.revealedSettingText(modik.getDisplayName(), settingWave), xMode + categoryWidth + 54.0F, yMode + 92.0F + ySettings)
                        .withFont(sfbold13)
                        .withColor(colorText)
                  );
                  if (PositionDelta.isHovered(
                     mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), xMode + categoryWidth + 50.0F, yMode + 92.0F + ySettings, 8.0F + valueWidth, 18.0F
                  )) {
                     this.gui.wantCursor(221188, 1);
                  }

                  xMode += valueWidth + 13.0F;
               }

               ySettings += yMode - waveY + 52.0F;
            }

            if (setting instanceof Targets mode) {
               float checkX = x;
               float checkY = y;
               float settHeight = 0.0F;

               for (Glow modik : mode.getValues()) {
                  float valueWidth = sfbold13.getTextWidth(modik.getDisplayName());
                  if (checkX + categoryWidth + 50.0F + valueWidth > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F) {
                     checkX = x;
                     checkY += 23.0F;
                  }

                  checkX += valueWidth + 13.0F;
               }

               settHeight += checkY - y + 52.0F;
               if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings + settHeight < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                  ySettings += checkY - y + 52.0F;
                  continue;
               }

               moduleText.text(
                  new PickerTitle(ClickGui.revealedSettingText(mode.getDisplayName(), settingWave), x + categoryWidth + 50.0F, waveY + 69.0F + ySettings)
                     .withColor(AccentUtil.textSecondary(255.0))
               );
               float xMode = x;
               float yMode = waveY;

               for (Glow modik : mode.getValues()) {
                  modik.getAnimation().animate(modik.getValue());
                  modik.getAnimation().update();
                  Color colorMode = Color.interpolateColors(AccentUtil.surface(255.0), AccentUtil.accent(255.0), modik.getAnimation().getValue());
                  Color colorText = Color.interpolateColors(AccentUtil.textSecondary(255.0), AccentUtil.textOnAccent(255.0), modik.getAnimation().getValue());
                  float valueWidth = sfbold13.getTextWidth(modik.getDisplayName());
                  if (xMode + categoryWidth + 50.0F + valueWidth > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 32.0F) {
                     xMode = x;
                     yMode += 23.0F;
                  }

                  float popW = 8.0F + valueWidth;
                  float popH = 18.0F;
                  moduleRects.rectSizedColor(
                     xMode + categoryWidth + 50.0F + (8.0F + valueWidth - popW) / 2.0F,
                     yMode + 92.0F + ySettings + (18.0F - popH) / 2.0F,
                     popW,
                     popH,
                     5.0F,
                     colorMode
                  );
                  moduleText.text(
                     new PickerTitle(ClickGui.revealedSettingText(modik.getDisplayName(), settingWave), xMode + categoryWidth + 54.0F, yMode + 92.0F + ySettings)
                        .withFont(sfbold13)
                        .withColor(colorText)
                  );
                  if (PositionDelta.isHovered(
                     mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), xMode + categoryWidth + 50.0F, yMode + 92.0F + ySettings, 8.0F + valueWidth, 18.0F
                  )) {
                     this.gui.wantCursor(221188, 1);
                  }

                  xMode += valueWidth + 13.0F;
               }

               ySettings += yMode - waveY + 52.0F;
            }

            if (setting instanceof SwapKey bind) {
               if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                  ySettings += 31.0F;
                  continue;
               }

                String key = tech.templar.util.render.GetKeyUtil.formatKeyName(
                   this.gui.binding != null && this.gui.binding == bind ? "..." : bind.getValue().stringKey());
               if (key.isBlank()) {
                  key = "UNKNOWN";
               }

               float keyWidth = sfbold14.getTextWidth(key);
               float keyBadgeX = x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 42.0F - 20.0F - keyWidth;
               float keyBadgeY = waveY + 69.0F + ySettings;
               moduleRects.rectSizedColor(keyBadgeX, keyBadgeY, 8.0F + keyWidth, 19.0F, 5.0F, AccentUtil.surface(255.0));
               if (PositionDelta.isHovered(mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), keyBadgeX, keyBadgeY, 8.0F + keyWidth, 19.0F)) {
                  this.gui.wantCursor(221188, 1);
               }

               float labelX = x + categoryWidth + 50.0F;
               float labelMax = Math.max(24.0F, keyBadgeX - labelX - 6.0F);
               this.gui
                  .drawSettingLabel(
                     moduleText,
                     sfbold14,
                     ClickGui.revealedSettingText(bind.getDisplayName(), settingWave),
                     labelX,
                     waveY + 70.0F + ySettings,
                     labelMax,
                     AccentUtil.textSecondary(255.0)
                  );
               moduleText.text(
                  new PickerTitle(key, x + categoryWidth + 43.0F + width / 2.0F - categoryWidth + 42.0F - 20.0F - keyWidth, waveY + 70.0F + ySettings)
                     .withColor(AccentUtil.accent(255.0))
               );
               ySettings += 31.0F;
            }

            if (setting instanceof Arrow stacks) {
               if (y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F || y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F) {
                  ySettings += 60.0F;
                  continue;
               }

               moduleText.text(
                  new PickerTitle(ClickGui.revealedSettingText(stacks.getDisplayName(), settingWave), x + categoryWidth + 50.0F, waveY + 69.0F + ySettings)
                     .withColor(AccentUtil.textSecondary(255.0))
               );
               Color colorStackNull = stacks.getValue() == null ? AccentUtil.accentSurface(255.0) : AccentUtil.surface(255.0);
               moduleRects.rectSizedColor(x + categoryWidth + 50.0F, waveY + 92.0F + ySettings, 25.0F, 25.0F, 5.0F, colorStackNull);
               moduleText.text(
                  new PickerTitle("\ue5cd", x + categoryWidth + 53.0F, waveY + 93.0F + ySettings).withFont(icons19).withColor(AccentUtil.textSecondary(255.0))
               );
               float stackAdderX = x + categoryWidth + 80.0F;
               ConcurrentLinkedQueue<ItemStack> stackItems = stacks.getStacks();
               if (!stackItems.isEmpty()) {
                  IdentityHashMap<ItemStack, Animation> removeAnimations = this.gui.stackRemoveAnimations.get(stacks);
                  if (removeAnimations == null) {
                     removeAnimations = new IdentityHashMap<>();
                     this.gui.stackRemoveAnimations.put(stacks, removeAnimations);
                  }

                  ClickGui.pruneStackRemoveAnimations(removeAnimations, stackItems);
                  float panelX = screenWidth / 2.0F - width / 2.0F + 20.0F;
                  float panelTop = screenHeight / 2.0F - height / 2.0F;
                  float itemClipX = panelX + categoryWidth + 25.0F;
                  float itemClipY = panelTop + 45.0F;
                  float itemClipWidth = width - 20.0F - (categoryWidth + 27.0F);
                  float itemClipHeight = height - 45.0F;

                  for (ItemStack stack : stackItems) {
                     float stackY = waveY + 92.0F + ySettings;
                     Color colorStack = stacks.getValue() != null && stacks.getValue().getDisplayName().equals(stack.getDisplayName())
                        ? AccentUtil.accentSurface(255.0)
                        : AccentUtil.surface(255.0);
                     moduleRects.rectSizedColor(stackAdderX, stackY, 25.0F, 25.0F, 5.0F, colorStack);
                     boolean stackHovered = PositionDelta.isHovered(mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), stackAdderX, stackY, 25.0F, 25.0F);
                     Animation removeAnimation = removeAnimations.get(stack);
                     if (removeAnimation == null) {
                        removeAnimation = new Animation(170L, Easing.EASE_OUT_QUART);
                        removeAnimations.put(stack, removeAnimation);
                     }

                     removeAnimation.animate(stackHovered);
                     removeAnimation.update();
                     float removeAlpha = (float)(removeAnimation.getValue() * this.gui.animation.getValue() * settingWave);
                     float removeX = stackAdderX + 18.0F;
                     float removeY = stackY + 18.0F;
                     if (!this.gui.guiTransformActive) {
                        SubmitRemoveButtonUtil.submitRemoveButton(removeX, removeY, removeAlpha, itemClipX, itemClipY, itemClipWidth, itemClipHeight);
                     }

                     if (PositionDelta.isHovered(mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), removeX, removeY, 8.0F, 8.0F)) {
                        this.gui.wantCursor(221188, 2);
                     }

                     if (!this.gui.guiTransformActive && this.gui.animation.getValue() > 0.5 && settingWave > 0.95F) {
                        SetGuiPassUtil.submit(stack, stackAdderX + 12.5F, stackY + 12.5F, 20.0F, itemClipX, itemClipY, itemClipWidth, itemClipHeight);
                     }

                     stackAdderX += 30.0F;
                     if (stackAdderX > x + categoryWidth + 39.0F + width / 2.0F - categoryWidth + 5.0F) {
                        ySettings += 30.0F;
                        stackAdderX = x + categoryWidth + 50.0F;
                     }
                  }
               }

               moduleRects.rectSizedColor(stackAdderX, waveY + 92.0F + ySettings, 25.0F, 25.0F, 5.0F, AccentUtil.surface(255.0));
               moduleRects.rectSizedColor(stackAdderX + 12.5F - 0.5F, waveY + 98.0F + ySettings, 1.0F, 13.0F, 0.0F, AccentUtil.textSecondary(255.0));
               moduleRects.rectSizedColor(stackAdderX + 6.0F, waveY + 92.0F + 12.5F - 0.5F + ySettings, 13.0F, 1.0F, 0.0F, AccentUtil.textSecondary(255.0));
               ySettings += 60.0F;
            }

            if (setting instanceof OpenLoader button) {
               if (!(y + ySettings > screenHeight / 2.0F + height / 2.0F - 60.0F) && !(y + ySettings < screenHeight / 2.0F - height / 2.0F - 60.0F)) {
                  button.getClickAnimation().animate(1.0);
                  button.getClickAnimation().update();
                  float bx = x + categoryWidth + 50.0F;
                  float by = waveY + 71.0F + ySettings;
                  float bw = width / 2.0F - categoryWidth + 20.0F;
                  float bh = 24.0F;
                  boolean hoveredBtn = PositionDelta.isHovered(mc.mouseHandler.xpos(), mc.mouseHandler.ypos(), bx, by, bw, bh);
                  if (hoveredBtn) {
                     this.gui.wantCursor(221188, 1);
                  }

                  float pop = (float)(0.94F + 0.06F * button.getClickAnimation().getValue());
                  float pbw = bw * pop;
                  float pbh = bh * pop;
                  Color colBtn = hoveredBtn ? AccentUtil.accentSurface(255.0) : AccentUtil.surface(255.0);
                  moduleRects.rectSizedColor(bx + (bw - pbw) / 2.0F, by + (bh - pbh) / 2.0F, pbw, pbh, 6.0F, colBtn);
                  float labelWidth = sfbold14.getTextWidth(ClientText.label(button.getLabel()));
                  moduleText.text(
                     new PickerTitle(ClickGui.revealedSettingText(ClientText.label(button.getLabel()), settingWave), bx + bw / 2.0F - labelWidth / 2.0F, by + 3.0F)
                        .withFont(sfbold14)
                        .withColor(AccentUtil.textPrimary(255.0))
                  );
                  ySettings += 34.0F;
               } else {
                  ySettings += 34.0F;
               }
            }
         }
      }

      Color.globalAlpha(modulesAlpha);
   }
}
