package tech.templar.ui;

import tech.templar.util.text.ClientText;
import tech.templar.render.core.Color;
import tech.templar.render.particle.SparkBatch;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.Outlines;
import tech.templar.render.UiTextBatch;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.ui.DurabilityBar;
import tech.templar.util.render.Highlight;
import tech.templar.util.render.Rects;
import tech.templar.util.render.Strokes;
import tech.templar.util.text.Texts;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;

public final class SubmitRemoveButtonUtil {
   public static final float REMOVE_SIZE = 8.0F;
   public static final List<ClippedButton> REMOVE_BUTTONS = new ArrayList<>();
   public static int removeButtonCount;
   public static final List<Highlight> ITEM_HIGHLIGHTS = new ArrayList<>();
   public static int itemHighlightCount;
   public static final List<DurabilityBar> DURABILITY_BARS = new ArrayList<>();
   public static int durabilityBarCount;
   public static final Panel AUCTION_HELPER = new Panel();
   public static boolean auctionHelperPending;

   public static void submitRemoveButton(float x, float y, float alpha, float[] clip) {
      if (!(alpha <= 0.01F)) {
         ClippedButton button = nextButton();
         button.x = x;
         button.y = y;
         button.alpha = Math.clamp(alpha, 0.0F, 1.0F);
         button.clip = clip;
         button.primitiveClip = false;
      }
   }

   public static void submitRemoveButton(float x, float y, float alpha, float clipX, float clipY, float clipWidth, float clipHeight) {
      if (!(alpha <= 0.01F)) {
         ClippedButton button = nextButton();
         button.x = x;
         button.y = y;
         button.alpha = Math.clamp(alpha, 0.0F, 1.0F);
         button.clip = null;
         button.primitiveClip = true;
         button.clipX = clipX;
         button.clipY = clipY;
         button.clipWidth = clipWidth;
         button.clipHeight = clipHeight;
      }
   }

   public static boolean hasPending() {
      return removeButtonCount != 0 || itemHighlightCount != 0 || durabilityBarCount != 0 || auctionHelperPending;
   }

   public static void submitDurability(ItemStack stack, float centerX, float centerY, float iconSize, float alpha) {
      if (stack != null && !stack.isEmpty() && stack.isBarVisible() && !(alpha <= 0.01F)) {
         if (durabilityBarCount == DURABILITY_BARS.size()) {
            DURABILITY_BARS.add(new DurabilityBar());
         }

         DurabilityBar bar = DURABILITY_BARS.get(durabilityBarCount++);
         float scale = UiTextBatch.isCollectingFrame() ? HudManager.getHudScale() : 1.0F;
         bar.unit = iconSize * scale / 16.0F;
         bar.x = centerX * scale - 6.0F * bar.unit;
         bar.y = centerY * scale + 5.0F * bar.unit;
         bar.filledPixels = Math.clamp(stack.getBarWidth(), 0, 13);
         bar.color = stack.getBarColor();
         bar.alpha = Math.clamp(alpha, 0.0F, 1.0F);
      }
   }

   public static void submitAuctionHelper(
      float x,
      float y,
      float width,
      float height,
      float scale,
      String input,
      int cursor,
      boolean focused,
      int found,
      List<String> rows,
      int hoveredRow,
      int removeHoveredRow,
      int draggedRow,
      boolean addHovered,
      boolean presetsOpen,
      boolean presetToggleHovered,
      int presetCount,
      String presetInput,
      int presetCursor,
      boolean presetFocused,
      List<String> presetRows,
      int hoveredPreset,
      int removeHoveredPreset,
      boolean presetSaveHovered
   ) {
      Panel panel = AUCTION_HELPER;
      panel.x = x;
      panel.y = y;
      panel.width = width;
      panel.height = height;
      panel.scale = Math.max(0.5F, scale);
      panel.input = input == null ? "" : input;
      panel.cursor = Math.clamp(cursor, 0, panel.input.length());
      panel.focused = focused;
      panel.found = Math.max(0, found);
      panel.hoveredRow = hoveredRow;
      panel.removeHoveredRow = removeHoveredRow;
      panel.draggedRow = draggedRow;
      panel.addHovered = addHovered;
      panel.rows.clear();
      panel.rows.addAll(rows);
      panel.presetsOpen = presetsOpen;
      panel.presetToggleHovered = presetToggleHovered;
      panel.presetCount = presetCount;
      panel.presetInput = presetInput == null ? "" : presetInput;
      panel.presetCursor = Math.clamp(presetCursor, 0, panel.presetInput.length());
      panel.presetFocused = presetFocused;
      panel.presetSaveHovered = presetSaveHovered;
      panel.hoveredPreset = hoveredPreset;
      panel.removeHoveredPreset = removeHoveredPreset;
      panel.presetRows.clear();
      panel.presetRows.addAll(presetRows);
      auctionHelperPending = true;
   }

   public static void submitItemHighlight(
      float x, float y, float width, float height, float radius, float softness, float thickness, Color shadow, Color fill, Color stroke
   ) {
      if (itemHighlightCount == ITEM_HIGHLIGHTS.size()) {
         ITEM_HIGHLIGHTS.add(new Highlight());
      }

      Highlight highlight = ITEM_HIGHLIGHTS.get(itemHighlightCount++);
      highlight.x = x;
      highlight.y = y;
      highlight.width = width;
      highlight.height = height;
      highlight.radius = radius;
      highlight.softness = softness;
      highlight.thickness = thickness;
      highlight.shadow = shadow;
      highlight.fill = fill;
      highlight.stroke = stroke;
   }

   public static void flush() {
      if (hasPending()) {
         try (
            SparkBatch shadows = new SparkBatch();
            Rects rects = new Rects();
            Outlines outlines = new Outlines();
            Texts text = new Texts();
         ) {
            Font iconFont = FontRegistry.icons(8);
            float iconHeight = iconFont.getTextHeight();
            if (auctionHelperPending) {
               renderAuctionHelper(shadows, rects, outlines, text, AUCTION_HELPER);
            }

            for (int i = 0; i < itemHighlightCount; i++) {
               Highlight highlight = ITEM_HIGHLIGHTS.get(i);
               shadows.rectSized(highlight.x, highlight.y, highlight.width, highlight.height, highlight.radius, highlight.softness, highlight.shadow);
               rects.rectSizedColor(highlight.x, highlight.y, highlight.width, highlight.height, highlight.radius, highlight.fill);
               outlines.rectSized(highlight.x, highlight.y, highlight.width, highlight.height, highlight.radius, highlight.thickness, highlight.stroke);
            }

            for (int i = 0; i < removeButtonCount; i++) {
               ClippedButton button = REMOVE_BUTTONS.get(i);
               if (button.insideClip()) {
                  float alpha = button.alpha;
                  rects.rectSizedColor(button.x, button.y, 8.0F, 8.0F, 4.0F, Color.of(74.0F, 31.0F, 42.0F, 225.0 * alpha));
                  text.text(
                     new PickerTitle("\ue5cd", button.x + 4.0F, button.y + 4.0F - iconHeight / 2.0F)
                        .withFont(iconFont)
                        .withColor(Color.of(255.0F, 255.0F, 255.0F, 255.0 * alpha))
                        .centered()
                  );
               }
            }

            if (itemHighlightCount != 0 || auctionHelperPending) {
               shadows.build().tryDraw();
            }

            rects.build().tryDraw();
            if (durabilityBarCount != 0) {
               try (Strokes durability = new Strokes()) {
                  for (int i = 0; i < durabilityBarCount; i++) {
                     DurabilityBar bar = DURABILITY_BARS.get(i);
                     durability.rectSizedColor(bar.x, bar.y, 13.0F * bar.unit, 2.0F * bar.unit, Color.of(0.0F, 0.0F, 0.0F, 255.0 * bar.alpha));
                     if (bar.filledPixels > 0) {
                        durability.rectSizedColor(
                           bar.x,
                           bar.y,
                           bar.filledPixels * bar.unit,
                           bar.unit,
                           Color.of(bar.color >> 16 & 0xFF, bar.color >> 8 & 0xFF, bar.color & 0xFF, 255.0 * bar.alpha)
                        );
                     }
                  }

                  durability.build().tryDraw();
               }
            }

            if (itemHighlightCount != 0 || auctionHelperPending) {
               outlines.build().tryDraw();
            }

            if (removeButtonCount != 0 || auctionHelperPending) {
               text.build().tryDraw();
            }
         } finally {
            resetButtons();
            resetHighlights();
            resetAuctionHelper();
            durabilityBarCount = 0;
         }
      }
   }

   public static void clear() {
      resetButtons();
      resetHighlights();
      resetAuctionHelper();
      durabilityBarCount = 0;
   }

   public static void renderAuctionHelper(SparkBatch shadows, Rects rects, Outlines outlines, Texts text, Panel panel) {
      float s = panel.scale;
      float x = panel.x;
      float y = panel.y;
      float w = panel.width;
      float h = panel.height;
      float radius = 7.0F * s;
      Font titleFont = FontRegistry.sfsemibold(Math.max(8, Math.round(11.0F * s)));
      Font bodyFont = FontRegistry.sfmedium(Math.max(7, Math.round(9.0F * s)));
      Font smallFont = FontRegistry.sfmedium(Math.max(7, Math.round(8.0F * s)));
      Font iconFont = FontRegistry.icons(Math.max(7, Math.round(9.0F * s)));
      Font smallIconFont = FontRegistry.icons(Math.max(6, Math.round(8.0F * s)));
      shadows.rectSized(x, y, w, h, radius, 6.0F * s, Color.of(0, 0, 0, 125));
      rects.rectSizedColor(x, y, w, h, radius, AccentUtil.bg(246.0));
      outlines.rectSized(x, y, w, h, radius, Math.max(1.0F, 0.7F * s), AccentUtil.surfaceLine(225.0));
      float pad = 7.0F * s;
      float titleY = y + 4.0F * s;
      text.text(new PickerTitle("AH Helper", x + pad, titleY).withFont(titleFont).withColor(AccentUtil.textPrimary(255.0)));
      String count = ClientText.label("Найдено: ") + panel.found;
      float badgePad = 4.0F * s;
      float badgeH = 11.0F * s;
      float badgeW = bodyFont.getTextWidth(count) + badgePad * 2.0F;
      float badgeX = x + w - pad - badgeW;
      float badgeY = y + 3.0F * s;
      rects.rectSizedColor(badgeX, badgeY, badgeW, badgeH, 4.0F * s, AccentUtil.accentDim(215.0));
      text.text(
         new PickerTitle(count, badgeX + badgeW / 2.0F, badgeY + badgeH / 2.0F - bodyFont.getTextHeight() / 2.0F)
            .withFont(bodyFont)
            .withColor(AccentUtil.textSecondary(255.0))
            .centered()
      );
      float inputX = x + 6.0F * s;
      float inputY = y + 18.0F * s;
      float inputH = 14.0F * s;
      float addW = 18.0F * s;
      float addX = x + w - 24.0F * s;
      float inputW = addX - inputX - 4.0F * s;
      renderField(rects, text, bodyFont, inputX, inputY, inputW, inputH, s, panel.input, panel.cursor, panel.focused, ClientText.label("Название чара..."));
      Color addBody = panel.addHovered ? AccentUtil.accent(255.0) : AccentUtil.accentSurface(255.0);
      rects.rectSizedColor(addX, inputY, addW, inputH, 4.0F * s, addBody);
      text.text(
         new PickerTitle("\ue145", addX + addW / 2.0F, inputY + inputH / 2.0F - iconFont.getTextHeight() / 2.0F)
            .withFont(iconFont)
            .withColor(AccentUtil.textOnAccent(255.0))
            .centered()
      );
      float listY = y + 36.0F * s;
      float rowH = 16.0F * s;
      if (panel.rows.isEmpty()) {
         text.text(
            new PickerTitle(ClientText.label("Добавь чар и уровень"), x + 9.0F * s, listY + rowH / 2.0F - bodyFont.getTextHeight() / 2.0F)
               .withFont(bodyFont)
               .withColor(AccentUtil.textMuted(235.0))
         );
      } else {
         for (int row = 0; row < panel.rows.size(); row++) {
            float rowY = listY + row * rowH;
            Color rowColor = row == panel.draggedRow
               ? AccentUtil.accentSurface(245.0)
               : (row == panel.hoveredRow ? AccentUtil.surfaceHover(245.0) : AccentUtil.surface(225.0));
            rects.rectSizedColor(x + 5.0F * s, rowY, w - 10.0F * s, rowH - 2.0F * s, 4.0F * s, rowColor);
            text.text(
               new PickerTitle("\ue945", x + 11.0F * s, rowY + (rowH - 2.0F * s) / 2.0F - smallIconFont.getTextHeight() / 2.0F)
                  .withFont(smallIconFont)
                  .withColor(row == panel.draggedRow ? AccentUtil.accentSoft(255.0) : AccentUtil.textMuted(245.0))
            );
            String shown = trimToWidth(bodyFont, panel.rows.get(row), w - 43.0F * s);
            text.text(
               new PickerTitle(shown, x + 21.0F * s, rowY + (rowH - 2.0F * s) / 2.0F - bodyFont.getTextHeight() / 2.0F)
                  .withFont(bodyFont)
                  .withColor(AccentUtil.textPrimary(255.0))
            );
            text.text(
               new PickerTitle("\ue5cd", x + w - 13.0F * s, rowY + (rowH - 2.0F * s) / 2.0F - smallIconFont.getTextHeight() / 2.0F)
                  .withFont(smallIconFont)
                  .withColor(row == panel.removeHoveredRow ? Color.of(255, 92, 122, 255) : AccentUtil.textMuted(220.0))
                  .centered()
            );
         }
      }

      float footerY = listY + Math.max(1, panel.rows.size()) * rowH;
      text.text(
         new PickerTitle("\ue945", x + 8.0F * s, footerY + 7.0F * s - smallIconFont.getTextHeight() / 2.0F)
            .withFont(smallIconFont)
            .withColor(AccentUtil.textMuted(210.0))
      );
      text.text(
         new PickerTitle(ClientText.label("строки"), x + 18.0F * s, footerY + 7.0F * s - smallFont.getTextHeight() / 2.0F)
            .withFont(smallFont)
            .withColor(AccentUtil.textMuted(210.0))
      );
      float presetButtonX = x + w - 67.0F * s;
      float presetButtonY = footerY + 1.0F * s;
      float presetButtonW = 62.0F * s;
      float presetButtonH = 12.0F * s;
      rects.rectSizedColor(
         presetButtonX,
         presetButtonY,
         presetButtonW,
         presetButtonH,
         4.0F * s,
         panel.presetToggleHovered ? AccentUtil.surfaceHover(245.0) : AccentUtil.surface(230.0)
      );
      text.text(
         new PickerTitle("\ue2c7", presetButtonX + 6.0F * s, presetButtonY + presetButtonH / 2.0F - smallIconFont.getTextHeight() / 2.0F)
            .withFont(smallIconFont)
            .withColor(panel.presetsOpen ? AccentUtil.accentSoft(255.0) : AccentUtil.textMuted(240.0))
      );
      text.text(
         new PickerTitle(ClientText.label("Пресеты ") + panel.presetCount, presetButtonX + 17.0F * s, presetButtonY + presetButtonH / 2.0F - smallFont.getTextHeight() / 2.0F)
            .withFont(smallFont)
            .withColor(AccentUtil.textSecondary(255.0))
      );
      if (panel.presetsOpen) {
         float presetInputY = footerY + 15.0F * s;
         renderField(
            rects, text, bodyFont, inputX, presetInputY, inputW, inputH, s, panel.presetInput, panel.presetCursor, panel.presetFocused, ClientText.label("Имя пресета...")
         );
         Color saveBody = panel.presetSaveHovered ? AccentUtil.accent(255.0) : AccentUtil.accentSurface(255.0);
         rects.rectSizedColor(addX, presetInputY, addW, inputH, 4.0F * s, saveBody);
         text.text(
            new PickerTitle("\ue161", addX + addW / 2.0F, presetInputY + inputH / 2.0F - iconFont.getTextHeight() / 2.0F)
               .withFont(iconFont)
               .withColor(AccentUtil.textOnAccent(255.0))
               .centered()
         );
         float presetListY = presetInputY + 18.0F * s;
         if (panel.presetRows.isEmpty()) {
            text.text(
               new PickerTitle(ClientText.label("Сохрани текущий список"), x + 9.0F * s, presetListY + rowH / 2.0F - bodyFont.getTextHeight() / 2.0F)
                  .withFont(bodyFont)
                  .withColor(AccentUtil.textMuted(235.0))
            );
         } else {
            for (int row = 0; row < panel.presetRows.size(); row++) {
               float rowY = presetListY + row * rowH;
               rects.rectSizedColor(
                  x + 5.0F * s,
                  rowY,
                  w - 10.0F * s,
                  rowH - 2.0F * s,
                  4.0F * s,
                  row == panel.hoveredPreset ? AccentUtil.surfaceHover(245.0) : AccentUtil.surface(225.0)
               );
               text.text(
                  new PickerTitle("\ue2c8", x + 11.0F * s, rowY + (rowH - 2.0F * s) / 2.0F - smallIconFont.getTextHeight() / 2.0F)
                     .withFont(smallIconFont)
                     .withColor(AccentUtil.accentSoft(245.0))
               );
               String shown = trimToWidth(bodyFont, panel.presetRows.get(row), w - 43.0F * s);
               text.text(
                  new PickerTitle(shown, x + 21.0F * s, rowY + (rowH - 2.0F * s) / 2.0F - bodyFont.getTextHeight() / 2.0F)
                     .withFont(bodyFont)
                     .withColor(AccentUtil.textPrimary(255.0))
               );
               text.text(
                  new PickerTitle("\ue5cd", x + w - 13.0F * s, rowY + (rowH - 2.0F * s) / 2.0F - smallIconFont.getTextHeight() / 2.0F)
                     .withFont(smallIconFont)
                     .withColor(row == panel.removeHoveredPreset ? Color.of(255, 92, 122, 255) : AccentUtil.textMuted(220.0))
                     .centered()
               );
            }
         }
      }
   }

   public static void renderField(
      Rects rects, Texts text, Font font, float x, float y, float width, float height, float scale, String value, int cursor, boolean focused, String hint
   ) {
      Color outline = focused ? AccentUtil.accent(255.0) : AccentUtil.surfaceLine(255.0);
      rects.rectSizedColor(x - scale, y - scale, width + 2.0F * scale, height + 2.0F * scale, 4.0F * scale, outline);
      rects.rectSizedColor(x, y, width, height, 3.0F * scale, AccentUtil.bgDeep(250.0));
      float textX = x + 5.0F * scale;
      float textY = y + height / 2.0F - font.getTextHeight() / 2.0F;
      if (value.isEmpty()) {
         text.text(new PickerTitle(hint, textX, textY).withFont(font).withColor(AccentUtil.textMuted(225.0)));
      } else {
         Window window = fitAroundCursor(font, value, cursor, Math.max(1.0F, width - 10.0F * scale));
         text.text(new PickerTitle(window.text(), textX, textY).withFont(font).withColor(AccentUtil.textPrimary(255.0)));
         if (focused && (System.currentTimeMillis() / 500L & 1L) == 0L) {
            float caretX = textX + font.getTextWidth(window.text().substring(0, window.cursor()));
            rects.rectSizedColor(caretX, y + 3.0F * scale, Math.max(1.0F, 0.65F * scale), height - 6.0F * scale, 0.5F * scale, AccentUtil.accent(255.0));
         }
      }
   }

   public static Window fitAroundCursor(Font font, String value, int cursor, float maxWidth) {
      int start = 0;
      int end = value.length();
      cursor = Math.clamp(cursor, 0, end);

      while (start < end && font.getTextWidth(value.substring(start, end)) > maxWidth) {
         if (cursor - start > end - cursor) {
            start++;
         } else {
            end--;
         }
      }

      return new Window(value.substring(start, end), Math.clamp(cursor - start, 0, end - start));
   }

   public static String trimToWidth(Font font, String value, float maxWidth) {
      if (font.getTextWidth(value) <= maxWidth) {
         return value;
      }

      String suffix = "…";
      int end = value.length();

      while (end > 0 && font.getTextWidth(value.substring(0, end) + suffix) > maxWidth) {
         end--;
      }

      return value.substring(0, end) + suffix;
   }

   public static ClippedButton nextButton() {
      if (removeButtonCount == REMOVE_BUTTONS.size()) {
         REMOVE_BUTTONS.add(new ClippedButton());
      }

      return REMOVE_BUTTONS.get(removeButtonCount++);
   }

   public static void resetButtons() {
      for (int i = 0; i < removeButtonCount; i++) {
         REMOVE_BUTTONS.get(i).clip = null;
      }

      removeButtonCount = 0;
   }

   public static void resetHighlights() {
      for (int i = 0; i < itemHighlightCount; i++) {
         Highlight highlight = ITEM_HIGHLIGHTS.get(i);
         highlight.shadow = null;
         highlight.fill = null;
         highlight.stroke = null;
      }

      itemHighlightCount = 0;
   }

   public static void resetAuctionHelper() {
      AUCTION_HELPER.rows.clear();
      AUCTION_HELPER.presetRows.clear();
      AUCTION_HELPER.input = "";
      AUCTION_HELPER.presetInput = "";
      auctionHelperPending = false;
   }
}
