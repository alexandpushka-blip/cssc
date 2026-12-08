package tech.templar.ui;
import tech.templar.util.text.ClientText;
import tech.templar.render.core.Color;
import tech.templar.network.PingUtil;
import tech.templar.render.Font;
import tech.templar.render.BrandLogo;
import tech.templar.render.FontRegistry;
import tech.templar.render.HudIcons;
import tech.templar.render.UiTextBatch;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.Animation;
import tech.templar.util.math.Easing;
import tech.templar.util.text.TextWidth;
import tech.templar.world.PlayerIdentity;
import tech.templar.util.net.OnReceiveUtil;
import com.google.gson.JsonObject;
import java.util.Locale;

public class Watermark extends Element {
   public static final float ROW_H = 24.0F;
   public static final float RADIUS = 8.0F;
   public static final float PAD = 8.0F;
   public static final float LOGO_SIZE = 22.0F;
   public static final float ICON_GAP = 4.0F;
   public static final float SECTION_GAP = 8.0F;
   public static final float DIVIDER_W = 1.0E-7F;
   public static final String LOGO = "\ue900";
   public static final long FPS_SAMPLE_MS = 500L;
   public static final long PING_SAMPLE_MS = 500L;
   public int frameCount;
   public long frameWindowStarted;
   public int liveFps;
   public double displayBps;
   public long lastFrame;
   public int cachedTpsTenths = Integer.MIN_VALUE;
   public int cachedSpeedTenths = Integer.MIN_VALUE;
   public String ticksText = "20.0 Ticks";
   public String speedText = "0.0 Bps";
   public boolean showPlayer = true;
   public boolean showFps = true;
   public boolean showPing = true;
   public boolean showCoords = true;
   public boolean showTicks = true;
   public boolean showSpeed = true;
   public static final float SETTINGS_W = 180.0F;
   public static final float SETTINGS_H = 186.0F;
   public final Animation settingsOpen = new Animation(160L, Easing.EASE_OUT_QUAD);
   public final Animation settingsCloseHover = new Animation(140L, Easing.EASE_OUT_QUAD);
   public final Animation[] toggleAnimations = new Animation[]{
      new Animation(140L, Easing.EASE_OUT_QUAD),
      new Animation(140L, Easing.EASE_OUT_QUAD),
      new Animation(140L, Easing.EASE_OUT_QUAD),
      new Animation(140L, Easing.EASE_OUT_QUAD),
      new Animation(140L, Easing.EASE_OUT_QUAD),
      new Animation(140L, Easing.EASE_OUT_QUAD)
   };

   public Watermark() {
      super("watermark", 8.0F, 8.0F);
   }

   @Override
   public void onRender() {
      Font text = FontRegistry.sfbold(13);
      Font icons = FontRegistry.wicon(14);

      String playerName = mc.getUser() != null && mc.getUser().getName() != null && !mc.getUser().getName().isBlank()
         ? mc.getUser().getName()
         : PlayerIdentity.current().watermarkText();
      String fps = this.countFps() + " Fps";
      int livePing = PingUtil.ping(500L);
      String ping = livePing < 0 ? "Offline" : livePing + " Ping";

      int px = 0;
      int py = 0;
      int pz = 0;
      double currentBps = 0.0;
      if (mc.player != null) {
         px = (int)Math.floor(mc.player.getX());
         py = (int)Math.floor(mc.player.getY());
         pz = (int)Math.floor(mc.player.getZ());
         currentBps = Math.hypot(mc.player.getX() - mc.player.xOld, mc.player.getZ() - mc.player.zOld) * 20.0;
      }

      this.displayBps = this.displayBps + (currentBps - this.displayBps) * 0.18;
      this.updateMetrics();
      String coords = px + " " + py + " " + pz;

      float brandW = BrandLogo.width(LOGO_SIZE);
      float playerW = itemWidth(icons, "e", text, playerName);
      float fpsW = metricWidth(icons, "f", text, fps);
      float pingW = metricWidth(icons, "I", text, ping);
      float coordsW = metricWidth(icons, "H", text, coords);
      float ticksW = metricWidth(icons, "J", text, this.ticksText);
      float speedW = metricWidth(icons, "D", text, this.speedText);
      float width = 16.0F + brandW;
      if (this.showPlayer) {
         width += dividerBlockWidth() + playerW;
      }
      if (this.showFps) {
         width += dividerBlockWidth() + fpsW;
      }
      if (this.showPing) {
         width += dividerBlockWidth() + pingW;
      }
      if (this.showCoords) {
         width += dividerBlockWidth() + coordsW;
      }
      if (this.showTicks) {
         width += dividerBlockWidth() + ticksW;
      }
      if (this.showSpeed) {
         width += dividerBlockWidth() + speedW;
      }

       this.setSize(width, ROW_H);
       float x = this.getX();
      float y = this.getY();
      UiTextBatch.panel(x, y, width, ROW_H, RADIUS);
      float cx = x + 8.0F;
      cx = this.drawBrand(cx, y);
      if (this.showPlayer) {
         cx = divider(cx, y);
         cx = drawItem(icons, "e", text, playerName, cx, y, false);
      }
      if (this.showFps) {
         cx = divider(cx, y);
         cx = drawMetric(icons, "f", text, fps, cx, y);
      }
      if (this.showPing) {
         cx = divider(cx, y);
         cx = drawMetric(icons, "I", text, ping, cx, y);
      }
      if (this.showCoords) {
         cx = divider(cx, y);
         cx = drawMetric(icons, "H", text, coords, cx, y);
      }
      if (this.showTicks) {
         cx = divider(cx, y);
         cx = drawMetric(icons, "J", text, this.ticksText, cx, y);
      }
      if (this.showSpeed) {
         cx = divider(cx, y);
         drawMetric(icons, "D", text, this.speedText, cx, y);
      }
   }

   public void updateMetrics() {
      long now = System.currentTimeMillis();
      this.lastFrame = now;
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

   public int countFps() {
      this.frameCount++;
      long now = System.currentTimeMillis();
      if (this.frameWindowStarted == 0L) {
         this.frameWindowStarted = now;
         this.liveFps = Math.max(0, mc.getFps());
         return this.liveFps;
      }

      long span = now - this.frameWindowStarted;
      if (span >= 500L) {
         this.liveFps = Math.max(0, Math.round(this.frameCount * 1000.0F / (float)Math.max(1L, span)));
         this.frameCount = 0;
         this.frameWindowStarted = now;
      }

      return this.liveFps;
   }

   public float drawBrand(float x, float rowY) {
      Color color = AccentUtil.accentIcon(255.0);
      float logoW = BrandLogo.draw(x, rowY + (ROW_H - LOGO_SIZE) * 0.5F, LOGO_SIZE, color);
      return x + logoW;
   }

   public static float itemWidth(Font iconFont, String glyph, Font textFont, String value) {
      return iconFont == FontRegistry.templar_icon(25)
         ? UiTextBatch.textWidth(iconFont, glyph) - 7.0F + UiTextBatch.textWidth(textFont, value)
         : UiTextBatch.textWidth(iconFont, glyph) + 4.0F + UiTextBatch.textWidth(textFont, value);
   }

   public static float metricWidth(Font iconFont, String glyph, Font textFont, String value) {
      return UiTextBatch.textWidth(iconFont, glyph) + 4.0F + TextWidth.width(textFont, value);
   }

   public static float drawMetric(Font iconFont, String glyph, Font textFont, String value, float x, float rowY) {
      UiTextBatch.text(iconFont, glyph, x, UiTextBatch.centerY(iconFont, rowY, 24.0F), AccentUtil.accentIcon(255.0));
      float textX = x + UiTextBatch.textWidth(iconFont, glyph) + 4.0F;
       TextWidth.draw(textFont, value, textX, UiTextBatch.centerY(textFont, rowY, 24.0F), AccentUtil.textPrimary(255.0));
      return x + metricWidth(iconFont, glyph, textFont, value);
   }

   public static float dividerBlockWidth() {
      return 16.0F;
   }

   public static float divider(float x, float rowY) {
      float lineX = x + 8.0F;
      UiTextBatch.rect(lineX, rowY + 6.0F, 1.0E-7F, 12.0F, 0.0F, UiTextBatch.dim(58.0));
      return lineX + 1.0E-7F + 8.0F;
   }

   public float animatedClientName(Font font, String str, float x, float rowY, Color accent, Color darkAccent) {
      double clock = System.currentTimeMillis() / 150.0;
      float cx = x;

      for (int i = 0; i < str.length(); i++) {
         char ch = str.charAt(i);
         float t = (float)((Math.sin(clock + i * 0.55) + 1.0) * 0.5);
         UiTextBatch.text(font, ch, cx, UiTextBatch.centerY(font, rowY, 24.0F), Color.interpolateColors(accent, darkAccent, t));
         cx += UiTextBatch.textWidth(font, ch);
      }

      return cx - x;
   }

   public static float drawItem(Font iconFont, String glyph, Font textFont, String value, float x, float rowY, boolean accentText) {
      if (iconFont == FontRegistry.templar_icon(25)) {
         x -= 5.0F;
      }

      UiTextBatch.text(iconFont, glyph, x, UiTextBatch.centerY(iconFont, rowY, 24.0F), AccentUtil.accentIcon(255.0));
      float textX = x + UiTextBatch.textWidth(iconFont, glyph) + 4.0F;
      if (iconFont == FontRegistry.templar_icon(25)) {
         textX -= 5.0F;
      }

      UiTextBatch.text(
          textFont, value, textX, UiTextBatch.centerY(textFont, rowY, 24.0F), accentText ? AccentUtil.accentText(255.0) : AccentUtil.textPrimary(255.0)
      );
      return textX + UiTextBatch.textWidth(textFont, value);
   }

   @Override
   public boolean hasSettings() {
      return true;
   }

   @Override
   public float settingsWidth() {
      return SETTINGS_W;
   }

   @Override
   public float settingsHeight() {
      return SETTINGS_H;
   }

   @Override
   public float settingsX() {
      float scale = HudManager.getHudScale();
       float screenWidth = mc.getWindow().getWidth() / scale;
      float right = this.getX() + this.getWidth() / scale + 6.0F;
      return right + SETTINGS_W <= screenWidth - 4.0F ? right : Math.max(4.0F, this.getX() - SETTINGS_W - 6.0F);
   }

   @Override
   public float settingsY() {
      float scale = HudManager.getHudScale();
       float screenHeight = mc.getWindow().getHeight() / scale;
      return Math.max(4.0F, Math.min(this.getY(), screenHeight - SETTINGS_H - 4.0F));
   }

   public float settingsDrawY() {
      return this.settingsY() + (1.0F - (float)this.settingsOpen.getValue()) * 6.0F;
   }

   @Override
   public boolean isSettingsHovered(double mouseX, double mouseY) {
      float scale = HudManager.getHudScale();
      float mx = (float)mouseX / scale;
      float my = (float)mouseY / scale;
      float sy = this.settingsDrawY();
      return mx >= this.settingsX() && mx <= this.settingsX() + SETTINGS_W && my >= sy && my <= sy + SETTINGS_H;
   }

   @Override
   public void renderSettings() {
      this.settingsOpen.update();
      float reveal = (float)this.settingsOpen.getValue();
      float scale = HudManager.getHudScale();
      float mx = HudManager.getMouseX() / scale;
      float my = HudManager.getMouseY() / scale;
      float sx = this.settingsX();
      float sy = this.settingsDrawY();
      boolean closeHovered = hovered(mx, my, sx + SETTINGS_W - 31.0F, sy + 7.0F, 23.0F, 23.0F);
      this.settingsCloseHover.animate(closeHovered);
      this.settingsCloseHover.update();
      boolean[] values = this.visibility();

      for (int i = 0; i < values.length; i++) {
         this.toggleAnimations[i].animate(values[i]);
         this.toggleAnimations[i].update();
      }

      Color.globalAlpha(reveal);
      UiTextBatch.panelFading(sx, sy, SETTINGS_W, SETTINGS_H, 10.0F, reveal);
      UiTextBatch.text(FontRegistry.sfbold(14), ClientText.label("Ватермарка"), sx + 10.0F, sy + 6.0F, AccentUtil.textPrimary(255.0));
      HudIcons.CLOSE.draw(
         15,
         sx + SETTINGS_W - 19.5F,
         sy + 18.5F,
         Color.interpolateColors(AccentUtil.textMuted(255.0), AccentUtil.accent(255.0), this.settingsCloseHover.getValue())
      );
      String[] labels = new String[]{ClientText.label("Ник"), "FPS", ClientText.label("Пинг"), ClientText.label("Координаты"), ClientText.label("Тики"), ClientText.label("Скорость")};

      for (int i = 0; i < labels.length; i++) {
         drawToggle(sx, sy, i, labels[i], (float)this.toggleAnimations[i].getValue(), mx, my);
      }

      Color.globalAlpha(1.0F);
   }

   public static void drawToggle(float sx, float sy, int index, String label, float active, float mx, float my) {
      float x = sx + 8.0F;
      float y = sy + 34.0F + index * 24.0F;
      float width = SETTINGS_W - 16.0F;
      UiTextBatch.settingsToggle(x, y, width, 24.0F, label, active, hovered(mx, my, x, y, width, 24.0F));
   }

   public static boolean hovered(float mouseX, float mouseY, float x, float y, float width, float height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   @Override
   public void settingsOpened() {
      this.settingsOpen.setValue(0.0);
      this.settingsOpen.animate(1.0);
   }

   @Override
   public void settingsClosing() {
      this.settingsOpen.animate(0.0);
   }

   @Override
   public boolean settingsCloseFinished() {
      return this.settingsOpen.getTarget() == 0.0 && this.settingsOpen.isFinished();
   }

   @Override
   public boolean settingsClick(double mouseX, double mouseY) {
      float scale = HudManager.getHudScale();
      float mx = (float)mouseX / scale;
      float my = (float)mouseY / scale;
      float sx = this.settingsX();
      float sy = this.settingsDrawY();
      if (hovered(mx, my, sx + SETTINGS_W - 31.0F, sy + 7.0F, 23.0F, 23.0F)) {
         HudManager.closeSettings(this);
         return true;
      }

      for (int i = 0; i < 6; i++) {
         if (hovered(mx, my, sx + 8.0F, sy + 34.0F + i * 24.0F, SETTINGS_W - 16.0F, 24.0F)) {
            this.setVisible(i, !this.visibility()[i]);
            HudManager.save();
            return true;
         }
      }

      return false;
   }

   public boolean[] visibility() {
      return new boolean[]{this.showPlayer, this.showFps, this.showPing, this.showCoords, this.showTicks, this.showSpeed};
   }

   public void setVisible(int index, boolean value) {
      switch (index) {
         case 0:
            this.showPlayer = value;
            break;
         case 1:
            this.showFps = value;
            break;
         case 2:
            this.showPing = value;
            break;
         case 3:
            this.showCoords = value;
            break;
         case 4:
            this.showTicks = value;
            break;
         default:
            this.showSpeed = value;
      }
   }

   @Override
   public void saveCustom(JsonObject object) {
      object.addProperty("showPlayer", this.showPlayer);
      object.addProperty("showFps", this.showFps);
      object.addProperty("showPing", this.showPing);
      object.addProperty("showCoords", this.showCoords);
      object.addProperty("showTicks", this.showTicks);
      object.addProperty("showSpeed", this.showSpeed);
   }

   @Override
   public void loadCustom(JsonObject object) {
      if (object.has("showPlayer")) {
         this.showPlayer = object.get("showPlayer").getAsBoolean();
      }

      if (object.has("showFps")) {
         this.showFps = object.get("showFps").getAsBoolean();
      }

      if (object.has("showPing")) {
         this.showPing = object.get("showPing").getAsBoolean();
      }

      if (object.has("showCoords")) {
         this.showCoords = object.get("showCoords").getAsBoolean();
      }

      if (object.has("showTicks")) {
         this.showTicks = object.get("showTicks").getAsBoolean();
      }

      if (object.has("showSpeed")) {
         this.showSpeed = object.get("showSpeed").getAsBoolean();
      }
   }
}
