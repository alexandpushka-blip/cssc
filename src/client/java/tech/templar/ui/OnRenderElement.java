package tech.templar.ui;
import tech.templar.util.text.ClientText;
import tech.templar.render.core.Color;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.UiTextBatch;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.Animation;
import tech.templar.util.math.Easing;
import tech.templar.util.net.OnReceiveUtil;
import tech.templar.util.text.TextWidth;

import com.google.gson.JsonObject;
import java.util.Locale;

public class OnRenderElement extends Element {
   public static final float ROW_H = 24.0F;
   public static final float RADIUS = 6.0F;
   public static final float PAD = 7.0F;
   public static final float ICON_GAP = 4.0F;
   public static final float SECTION_GAP = 8.0F;
   public static final float DIVIDER_W = 1.0E-7F;
   public static final float ATTACHED_GAP = 6.0F;
   public static final float SETTINGS_W = 196.0F;
   public static final float SETTINGS_H = 65.0F;
   public static final float SETTINGS_RADIUS = 10.0F;
   public static final float SETTINGS_ROW_H = 27.0F;
   public double displayBps;
   public long lastFrame;
   public int cachedTpsTenths = Integer.MIN_VALUE;
   public int cachedSpeedTenths = Integer.MIN_VALUE;
   public String ticksText = "20.0 Ticks";
   public String speedText = "0.0 Bps";
   public final float[] coordsZone = new float[4];
   public String rawCoords = "0 0 0";
   public boolean wasMouseDown;
   public float coordsHover;
   public long copiedUntil;
   public boolean attachedToWatermark = true;
   public final Animation settingsOpenAnimation = new Animation(210L, Easing.EASE_OUT_QUART);
   public final Animation settingsCloseHover = new Animation(150L, Easing.EASE_OUT_QUART);
   public final Animation settingsRowHover = new Animation(150L, Easing.EASE_OUT_QUART);
   public final Animation settingsAttachAnimation = new Animation(180L, Easing.EASE_OUT_QUART);

   public OnRenderElement() {
      super("watermark2", 8.0F, 38.0F);
   }

   @Override
   public void onRender() {
      // Merged into the single long watermark: this element no longer draws its own row.
      this.setWidth(0.0F);
      this.setHeight(0.0F);
   }

   public void updateAttachment(float ownWidth) {
      float scale = HudManager.getHudScale();
      Watermark watermark = HudManager.watermark();
      float watermarkWidth = watermark.getWidth() / scale;
      float watermarkHeight = watermark.getHeight() / scale;
      float targetX = watermark.getX() + (watermarkWidth - ownWidth) * 0.5F;
      float targetY = watermark.getY() + watermarkHeight + 6.0F;
      this.snapTo(targetX * scale, targetY * scale);
   }

   public void updateMetricText() {
      int tpsTenths = (int)Math.round(OnReceiveUtil.getTps() * 10.0);
      if (tpsTenths != this.cachedTpsTenths) {
         this.cachedTpsTenths = tpsTenths;
         this.ticksText = String.format(Locale.US, "%.1f Ticks", tpsTenths / 10.0);
      }

      int speedTenths = (int)Math.round(this.displayBps * 10.0);
      if (speedTenths != this.cachedSpeedTenths) {
         this.cachedSpeedTenths = speedTenths;
         this.speedText = String.format(Locale.US, "%.1f Bps", speedTenths / 10.0);
      }
   }

   public static float itemWidth(Font iconFont, String glyph, Font textFont, String value) {
      return UiTextBatch.textWidth(iconFont, glyph) + 4.0F + TextWidth.width(textFont, value);
   }

   public static float dividerBlockWidth() {
      return 16.0F;
   }

   public static float divider(float x, float rowY) {
      float lineX = x + 8.0F;
      UiTextBatch.rect(lineX, rowY + 6.0F, 1.0E-7F, 12.0F, 0.0F, UiTextBatch.dim(58.0));
      return lineX + 1.0E-7F + 8.0F;
   }

   public void handleCoordsClick(float dt) {
      if (!HudManager.isEditorOpen()) {
         this.wasMouseDown = false;
         this.coordsHover = this.coordsHover + (0.0F - this.coordsHover) * Math.min(1.0F, dt * 14.0F);
      } else {
         float scale = HudManager.getHudScale();
         float mouseX = HudManager.getMouseX() / scale;
         float mouseY = HudManager.getMouseY() / scale;
         boolean inside = mouseX >= this.coordsZone[0]
            && mouseX <= this.coordsZone[0] + this.coordsZone[2]
            && mouseY >= this.coordsZone[1]
            && mouseY <= this.coordsZone[1] + this.coordsZone[3];
         this.coordsHover = this.coordsHover + ((inside ? 1.0F : 0.0F) - this.coordsHover) * Math.min(1.0F, dt * 14.0F);
         boolean down = HudManager.isLeftMouseDown();
         if (down && !this.wasMouseDown && inside && !HudManager.hasDragOwner()) {
            mc.keyboardHandler.setClipboard(this.rawCoords);
            this.copiedUntil = System.currentTimeMillis() + 900L;
         }

         this.wasMouseDown = down;
      }
   }

   @Override
   public boolean draggable() {
      return !this.attachedToWatermark;
   }

   @Override
   public boolean hasSettings() {
      return false;
   }

   @Override
   public float settingsWidth() {
      return 196.0F;
   }

   @Override
   public float settingsHeight() {
      return 65.0F;
   }

   @Override
   public float settingsX() {
      float scale = HudManager.getHudScale();
       float screenWidth = mc.getWindow().getWidth() / scale;
      float right = this.getX() + this.getWidth() / scale + 6.0F;
      return right + 196.0F <= screenWidth - 4.0F ? right : Math.max(4.0F, this.getX() - 196.0F - 6.0F);
   }

   @Override
   public float settingsY() {
      float scale = HudManager.getHudScale();
       float screenHeight = mc.getWindow().getHeight() / scale;
      return Math.max(4.0F, Math.min(this.getY(), screenHeight - 65.0F - 4.0F));
   }

   @Override
   public boolean isSettingsHovered(double mouseX, double mouseY) {
      float scale = HudManager.getHudScale();
      float mx = (float)mouseX / scale;
      float my = (float)mouseY / scale;
      return hovered(mx, my, this.settingsX(), this.settingsY(), 196.0F, 65.0F);
   }

   @Override
   public void renderSettings() {
      this.settingsOpenAnimation.update();
      float reveal = (float)this.settingsOpenAnimation.getValue();
      float sx = this.settingsX();
      float sy = this.settingsY() + (1.0F - reveal) * 6.0F;
      float closeSize = 21.0F;
      float closeX = sx + 196.0F - closeSize - 10.0F;
      float closeY = sy + 10.0F;
      float rowX = sx + 8.0F;
      float rowY = sy + 30.0F;
      float rowW = 180.0F;
      float scale = HudManager.getHudScale();
      float mouseX = HudManager.getMouseX() / scale;
      float mouseY = HudManager.getMouseY() / scale;
      boolean closeHovered = hovered(mouseX, mouseY, closeX + 2.0F, closeY - 2.0F, closeSize, closeSize + 4.0F);
      boolean rowHovered = hovered(mouseX, mouseY, rowX, rowY, rowW, 27.0F);
      this.settingsCloseHover.animate(closeHovered);
      this.settingsRowHover.animate(rowHovered);
      this.settingsAttachAnimation.animate(this.attachedToWatermark);
      this.settingsCloseHover.update();
      this.settingsRowHover.update();
      this.settingsAttachAnimation.update();
      Font titleFont = FontRegistry.sfbold(14);
      Font closeFont = FontRegistry.icons(18);
      Color.globalAlpha(reveal);
      UiTextBatch.panelFading(sx, sy, 196.0F, 65.0F, 10.0F, reveal);
      UiTextBatch.text(titleFont, ClientText.label("Инфо-панель"), sx + 10.0F, sy + 6.0F, AccentUtil.textPrimary(255.0));
      float closeHover = (float)this.settingsCloseHover.getValue();
      Color closeColor = Color.interpolateColors(AccentUtil.textMuted(255.0), AccentUtil.accent(255.0), closeHover);
      UiTextBatch.text(closeFont, "\ue5cd", closeX + 4.0F, closeY, closeColor);
      UiTextBatch.settingsToggle(rowX, rowY, rowW, 27.0F, ClientText.label("Привязка к ватермарке"), (float)this.settingsAttachAnimation.getValue(), rowHovered);
      Color.globalAlpha(1.0F);
   }

   @Override
   public void settingsOpened() {
      if (this.settingsOpenAnimation.getTarget() == 0.0 && !this.settingsOpenAnimation.isFinished() && this.settingsOpenAnimation.getValue() > 0.0) {
         this.settingsOpenAnimation.animate(1.0);
      } else {
         this.settingsOpenAnimation.setValue(0.0);
         this.settingsOpenAnimation.animate(1.0);
      }
   }

   @Override
   public void settingsClosing() {
      this.settingsOpenAnimation.animate(0.0);
   }

   @Override
   public boolean settingsCloseFinished() {
      return this.settingsOpenAnimation.getTarget() == 0.0 && this.settingsOpenAnimation.isFinished();
   }

   @Override
   public boolean settingsClick(double mouseX, double mouseY) {
      float scale = HudManager.getHudScale();
      float mx = (float)mouseX / scale;
      float my = (float)mouseY / scale;
      float sx = this.settingsX();
      float sy = this.settingsY();
      float closeSize = 21.0F;
      float closeX = sx + 196.0F - closeSize - 10.0F;
      float closeY = sy + 10.0F;
      float rowX = sx + 8.0F;
      float rowY = sy + 30.0F;
      if (hovered(mx, my, closeX + 2.0F, closeY - 2.0F, closeSize, closeSize + 4.0F)) {
         HudManager.closeSettings(this);
         return true;
      }

      if (hovered(mx, my, rowX, rowY, 180.0F, 27.0F)) {
         this.attachedToWatermark = !this.attachedToWatermark;
         if (this.attachedToWatermark) {
            this.updateAttachment(this.getWidth() / scale);
         }

         HudManager.save();
         return true;
      } else {
         return false;
      }
   }

   public static boolean hovered(float mouseX, float mouseY, float x, float y, float width, float height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   @Override
   public void saveCustom(JsonObject object) {
      object.addProperty("attachedToWatermark", this.attachedToWatermark);
   }

   @Override
   public void loadCustom(JsonObject object) {
      if (object.has("attachedToWatermark")) {
         this.attachedToWatermark = object.get("attachedToWatermark").getAsBoolean();
      }
   }

   public boolean isAttachedToWatermark() {
      return this.attachedToWatermark;
   }

   public static float drawItem(Font iconFont, String glyph, Font textFont, String value, float x, float rowY) {
      return drawItem(iconFont, glyph, textFont, value, x, rowY, null);
   }

   public static float drawItem(Font iconFont, String glyph, Font textFont, String value, float x, float rowY, Color textOverride) {
      UiTextBatch.text(iconFont, glyph, x, UiTextBatch.centerY(iconFont, rowY, 24.0F), UiTextBatch.accent(255.0));
      float textX = x + UiTextBatch.textWidth(iconFont, glyph) + 4.0F;
      TextWidth.draw(textFont, value, textX, UiTextBatch.centerY(textFont, rowY, 24.0F), textOverride != null ? textOverride : UiTextBatch.white(245.0));
      return textX + TextWidth.width(textFont, value);
   }
}
