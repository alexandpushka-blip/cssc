package tech.templar.ui;

import tech.templar.util.text.ClientText;

import tech.templar.render.core.Color;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.HudIcons;
import tech.templar.render.UiTextBatch;
import tech.templar.util.render.AccentUtil;

import java.util.ArrayList;
import java.util.List;

public class ClampPreservesCenterElement extends Element {
   public static final float TOAST_HEIGHT = 26.0F;
   public static final float TOAST_GAP = 4.0F;
   public static final float PAD_X = 8.0F;
   public static final float ICON_SIZE = 14.0F;
   public static final float ICON_GAP = 6.0F;
   public static final float TEXT_GAP = 5.0F;
   public static final float MIN_WIDTH = 120.0F;
   public static final float RADIUS = 6.0F;
   public static final float WIDTH_SAFETY = 6.0F;
   public static final int BG_RGB = 0x0C0D10;
   public static final int MAX_SLOTS = 7;
   public static final Notification EDITOR_ENABLED = Notification.toggle(NotificationService.categoryGlyph(tech.templar.base.module.Category.Combat), "Модуль", true, Long.MAX_VALUE);
   public static final Notification EDITOR_DISABLED = Notification.toggle(NotificationService.categoryGlyph(tech.templar.base.module.Category.Combat), "Модуль", false, Long.MAX_VALUE);
   public static final List<Notification> EDITOR_PLACEHOLDER_LIST = List.of(EDITOR_ENABLED, EDITOR_DISABLED);
   public long lastFrameMs;
   public boolean resetReflow;

   public ClampPreservesCenterElement() {
      super("notifications", 700.0F, 700.0F);
      this.setWidth(MIN_WIDTH);
      this.setHeight(TOAST_HEIGHT);
   }

   @Override
   public boolean clampPreservesCenter() {
      return true;
   }

   @Override
   public float resizeAnchorX(float scale) {
      return this.getWidth() * 0.5F;
   }

   @Override
   public float resizeAnchorY(float scale) {
      return TOAST_HEIGHT * scale * 0.5F;
   }

   @Override
   public void onViewportChanged() {
      this.resetReflow = true;
   }

   @Override
   public float[] defaultPosition(int screenWidth, int screenHeight) {
      float scale = HudManager.getHudScale();
      return new float[]{screenWidth / 2.0F - this.getWidth() / 2.0F, screenHeight / 2.0F - TOAST_HEIGHT * scale / 2.0F};
   }

   @Override
   public void onRender() {
      List<Notification> live = new ArrayList<>(NotificationService.tick());
      boolean editor = HudManager.isEditorOpen();
      if (live.isEmpty() && !editor) {
         this.setWidthKeepingCenter(MIN_WIDTH);
         this.setHeight(TOAST_HEIGHT);
         return;
      }

      Font titleFont = FontRegistry.sfbold(12);
      Font detailFont = FontRegistry.sfbold(12);
      List<Notification> toDraw = live;
      boolean placeholder = live.isEmpty();
      if (placeholder) {
         EDITOR_ENABLED.posY = Float.NaN;
         EDITOR_DISABLED.posY = Float.NaN;
         toDraw = EDITOR_PLACEHOLDER_LIST;
      }

      float maxWidth = MIN_WIDTH;
      for (Notification notification : toDraw) {
         maxWidth = Math.max(maxWidth, notificationWidth(notification, titleFont, detailFont));
      }

      int slotCount = placeholder ? toDraw.size() : Math.min(toDraw.size(), MAX_SLOTS);
      float stackHeight = slotCount * TOAST_HEIGHT + Math.max(0, slotCount - 1) * TOAST_GAP;
       this.setWidthKeepingCenter(maxWidth);
       this.setSize(maxWidth, Math.max(TOAST_HEIGHT, stackHeight));
      float x = this.getX();
      float y = this.getY();
      float dt = this.frameDt();
      float step = TOAST_HEIGHT + TOAST_GAP;
      float lastSlotY = y + Math.max(0, slotCount - 1) * step;

      for (int i = 0; i < toDraw.size(); i++) {
         Notification n = toDraw.get(i);
         float progress = placeholder ? 1.0F : n.progress();
         float targetY = i < MAX_SLOTS ? y + i * step : lastSlotY;
         if (!this.resetReflow && !Float.isNaN(n.posY)) {
            float t = 1.0F - (float)Math.exp(-18.0F * dt);
            n.posY += (targetY - n.posY) * t;
            if (Math.abs(targetY - n.posY) < 0.15F) {
               n.posY = targetY;
            }
         } else {
            n.posY = targetY;
         }

         float rowY = n.posY;
         float width = maxWidth;
         float dx = x;
         Color.globalAlpha(progress);
         try {
            drawNotification(n, dx, rowY, width, titleFont, detailFont);
         } finally {
            Color.globalAlpha(1.0F);
         }
      }

      this.resetReflow = false;
   }

   public static void drawNotification(Notification n, float dx, float rowY, float width, Font titleFont, Font detailFont) {
      UiTextBatch.panel(dx, rowY, width, TOAST_HEIGHT, RADIUS);
      if (n.getKind() == NotificationType.PLAYER_GPS) {
         UiTextBatch.rect(dx, rowY, width, TOAST_HEIGHT, RADIUS, Color.of(120, 35, 45, 50));
      }

      boolean toggle = n.getKind() == NotificationType.TOGGLE;
      String title = n.getTitle() == null ? "" : n.getTitle();
      String detail = toggle ? (n.isEnabled() ? ClientText.label("Включен") : ClientText.label("Выключен")) : n.getDetail();
      // The icon always stays the module/category icon (no on/off toggle icon),
      // the state is conveyed by the coloured text only.
      HudIcons.Glyph glyph = n.getIconGlyph();
      Color glyphColor = toggle
         ? AccentUtil.accentIcon(255.0)
         : (n.getKind() == NotificationType.PLAYER_GPS ? Color.of(255, 92, 102, 255) : AccentUtil.accentIcon(255.0));

      float centerY = UiTextBatch.centerY(titleFont, rowY, TOAST_HEIGHT);
      float iconCx = dx + PAD_X + ICON_SIZE * 0.5F;
      float iconCy = rowY + TOAST_HEIGHT * 0.5F;
      if (n.getStack() != null) {
         SetGuiPassUtil.submit(n.getStack(), iconCx, iconCy, 13.0F, 1.0F);
      } else if (glyph != null) {
         glyph.draw(15, iconCx, iconCy, glyphColor);
      }

      float textX = dx + PAD_X + ICON_SIZE + ICON_GAP;
      float availW = width - (textX - dx) - PAD_X;
      float detailW = detail == null || detail.isEmpty() ? 0.0F : UiTextBatch.textWidth(detailFont, detail);
      float detailPart = detailW > 0.0F ? TEXT_GAP + detailW : 0.0F;
      String shownTitle = fitText(titleFont, title, Math.max(12.0F, availW - detailPart));
      float titleW = UiTextBatch.textWidth(titleFont, shownTitle);
      UiTextBatch.text(titleFont, shownTitle, textX, centerY, UiTextBatch.white(250.0));

      if (detail != null && !detail.isEmpty()) {
         int dc = n.getDetailColor();
         Color detailColor;
         if (toggle) {
            detailColor = n.isEnabled() ? AccentUtil.accentText(235.0) : Color.of(255, 92, 102, 235);
         } else if (dc != 0) {
            detailColor = AccentUtil.textColor(dc, 235.0);
         } else {
            detailColor = UiTextBatch.white(165.0);
         }

         float detailX = textX + titleW + TEXT_GAP;
         float detailMaxW = dx + width - PAD_X - detailX;
         UiTextBatch.text(detailFont, fitText(detailFont, detail, detailMaxW), detailX, UiTextBatch.centerY(detailFont, rowY, TOAST_HEIGHT), detailColor);
      }
   }

   public static String fitText(Font font, String text, float maxWidth) {
      if (text == null) return "";
      if (UiTextBatch.textWidth(font, text) <= maxWidth) return text;
      String s = text;
      while (s.length() > 1 && UiTextBatch.textWidth(font, s + "..") > maxWidth) {
         s = s.substring(0, s.length() - 1);
      }
      return s + "..";
   }

   public float frameDt() {
      long now = System.currentTimeMillis();
      float dt = this.lastFrameMs == 0L ? 0.016F : Math.min((float)(now - this.lastFrameMs) / 1000.0F, 0.05F);
      this.lastFrameMs = now;
      return dt;
   }

   public static float notificationWidth(Notification n, Font titleFont, Font detailFont) {
      String title = n.getTitle() == null ? "" : n.getTitle();
      String detail = n.getKind() == NotificationType.TOGGLE
         ? (n.isEnabled() ? ClientText.label("Включен") : ClientText.label("Выключен"))
         : n.getDetail();
      float width = PAD_X + ICON_SIZE + ICON_GAP + UiTextBatch.textWidth(titleFont, title) + PAD_X + WIDTH_SAFETY;
      if (detail != null && !detail.isEmpty()) {
         width += TEXT_GAP + UiTextBatch.textWidth(detailFont, detail);
      }

      return Math.clamp(width, MIN_WIDTH, 460.0F);
   }
}
