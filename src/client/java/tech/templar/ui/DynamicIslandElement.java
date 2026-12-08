package tech.templar.ui;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import tech.templar.network.PingUtil;
import tech.templar.render.BrandLogo;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.UiTextBatch;
import tech.templar.render.core.Color;
import tech.templar.util.player.WindowsMediaSessionReader;
import tech.templar.util.render.AccentUtil;

public final class DynamicIslandElement extends Element {
   public static final float HEIGHT = 30.0F;
   public static final float TOP = 5.0F;
   public static final float GAP = 10.0F;
   public static final float PAD_X = 13.0F;
   public static final float CLOCK_SIZE = 13.0F;
   public static final float BAR_WIDTH = 4.0F;
   public static final float BAR_GAP = 2.5F;
   public static final float LOGO_HEIGHT = 15.0F;
   private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);
   private static final float[] EQ_MIN = {2.0F, 2.0F, 2.0F, 2.0F};
   private final float[] equalizer = {5.1F, 3.8F, 7.2F, 4.4F};
   private final float[] equalizerSpeed = {3.2F, -2.7F, 2.1F, -3.5F};
   private float capsuleWidth;
   private long lastFrameNanos;
   private long nextPingAt;
   private int ping = -1;

   public DynamicIslandElement() {
      super("dynamicisland", 0.0F, TOP);
   }

   @Override
   public float[] defaultPosition(int screenWidth, int screenHeight) {
      return new float[]{screenWidth * 0.5F, TOP * HudManager.getHudScale()};
   }

   @Override
   public boolean draggable() {
      return false;
   }

   @Override
   public void onRender() {
      long now = System.nanoTime();
      float dt = this.lastFrameNanos == 0L ? 1.0F / 60.0F : Math.clamp((now - this.lastFrameNanos) / 1.0E9F, 0.0F, 0.05F);
      this.lastFrameNanos = now;
      this.updateEqualizer(dt);

      Font clockFont = FontRegistry.sfmedium(Math.round(CLOCK_SIZE));
      Font textFont = FontRegistry.sfregular(Math.round(CLOCK_SIZE));
      String clock = LocalTime.now().format(CLOCK);
      float clockWidth = UiTextBatch.textWidth(clockFont, clock);
      State state = this.state(textFont);
      float wantedCapsule = PAD_X * 2.0F + state.width;
      if (this.capsuleWidth <= 0.0F) {
         this.capsuleWidth = wantedCapsule;
      } else {
         this.capsuleWidth += (wantedCapsule - this.capsuleWidth) * 0.18F;
      }

      float groupWidth = clockWidth + GAP + this.capsuleWidth + GAP + this.linkWidth();
      this.setSize(groupWidth, HEIGHT);
      float scale = HudManager.getHudScale();
      this.setRawPosition(Minecraft.getInstance().getWindow().getWidth() * 0.5F - groupWidth * scale * 0.5F, TOP * scale, true);
      float x = this.getX();
      float y = this.getY();
      UiTextBatch.text(clockFont, clock, x, UiTextBatch.centerY(clockFont, y, HEIGHT),
         AccentUtil.of(ThemeManager.isLightBackground() ? AccentUtil.WHITE : AccentUtil.TEXT_SECONDARY, 235.0));

      float capsuleX = x + clockWidth + GAP;
      UiTextBatch.blur(capsuleX, y, this.capsuleWidth, HEIGHT, HEIGHT * 0.5F);
      // On the blur theme the capsule stays mostly clear so the frosted backdrop is visible.
      double panelAlpha = ThemeManager.isBlurBackground() ? 90.0 : 255.0;
      UiTextBatch.rect(capsuleX, y, this.capsuleWidth, HEIGHT, HEIGHT * 0.5F, AccentUtil.bg(panelAlpha));
      UiTextBatch.stroke(capsuleX, y, this.capsuleWidth, HEIGHT, HEIGHT * 0.5F, 0.75F, AccentUtil.surfaceLine(120.0));
      this.drawState(state, textFont, capsuleX, y);
      this.drawConnection(capsuleX + this.capsuleWidth + GAP, y, now);
   }

   private State state(Font textFont) {
      Notification notification = this.activeNotification();
      if (notification != null) {
         String title = notification.getTitle() == null ? "" : notification.getTitle();
         String detail = notification.getKind() == NotificationType.TOGGLE
            ? (notification.isEnabled() ? "включен" : "выключен") : notification.getDetail();
         String message = detail == null || detail.isBlank() ? title : title + " " + detail;
         int marker = notification.getKind() == NotificationType.TOGGLE
            ? (notification.isEnabled() ? 0xFF52D273 : 0xFFE45B65)
            : notification.getKind() == NotificationType.PLAYER_GPS ? 0xFF73A9F5 : 0xFF8AB8E8;
         return new State(Kind.NOTIFICATION, message, 12.0F + UiTextBatch.textWidth(textFont, message), marker);
      }

      WindowsMediaSessionReader.Snapshot media = WindowsMediaSessionReader.INSTANCE.snapshot();
      if (media.active() && !media.title().isBlank()) {
         String title = media.title();
         if (title.length() > 22) {
            title = title.substring(0, 20) + "…";
         }
         return new State(Kind.MUSIC, title, UiTextBatch.textWidth(textFont, title) + GAP + BAR_WIDTH * 4.0F + BAR_GAP * 3.0F, 0);
      }

      String title = "Templar";
      return new State(Kind.IDLE, title, BrandLogo.width(LOGO_HEIGHT) + GAP + UiTextBatch.textWidth(textFont, title), 0);
   }

   private void drawState(State state, Font textFont, float x, float y) {
      float contentX = x + PAD_X;
      float centerY = y + HEIGHT * 0.5F;
      if (state.kind == Kind.NOTIFICATION) {
         float dot = 7.0F;
         UiTextBatch.rect(contentX, centerY - dot * 0.5F, dot, dot, dot * 0.5F, Color.ofRGBA(state.markerColor));
         UiTextBatch.text(textFont, state.text, contentX + dot + 5.0F,
            UiTextBatch.centerY(textFont, y, HEIGHT), AccentUtil.textPrimary(255.0));
      } else if (state.kind == Kind.MUSIC) {
         UiTextBatch.text(textFont, state.text, contentX, UiTextBatch.centerY(textFont, y, HEIGHT), AccentUtil.textPrimary(255.0));
         float barsX = contentX + UiTextBatch.textWidth(textFont, state.text) + GAP;
         for (int i = 0; i < this.equalizer.length; i++) {
            float barHeight = this.equalizer[i];
            UiTextBatch.rect(barsX + i * (BAR_WIDTH + BAR_GAP), centerY - barHeight * 0.5F,
               BAR_WIDTH, barHeight, 1.0F, AccentUtil.textPrimary(230.0));
         }
      } else {
         BrandLogo.draw(contentX, centerY - LOGO_HEIGHT * 0.5F, LOGO_HEIGHT, AccentUtil.accentText(255.0));
         float textX = contentX + BrandLogo.width(LOGO_HEIGHT) + GAP;
         UiTextBatch.text(textFont, state.text, textX, UiTextBatch.centerY(textFont, y, HEIGHT), AccentUtil.textPrimary(255.0));
      }
   }

   private void drawConnection(float x, float y, long now) {
      if (now >= this.nextPingAt) {
         this.ping = PingUtil.ping(500L);
         this.nextPingAt = now + 500_000_000L;
      }

      int active = this.ping < 0 ? 0 : this.ping <= 50 ? 4 : this.ping <= 80 ? 3 : this.ping <= 120 ? 2 : this.ping <= 180 ? 1 : 0;
      float bottom = y + HEIGHT * 0.78F;
      double seconds = now / 1.0E9;
      for (int i = 0; i < 4; i++) {
         float phase = (float)(seconds * Math.PI * 2.0 / 3.8 + i * 0.8);
         boolean lit = i < active;
         float breath = lit ? 0.8F + 0.2F * (float)Math.sin(phase) : 0.3F + 0.05F * (float)Math.sin(phase);
         float maxHeight = 6.0F + i * 3.0F;
         float height = Math.max(1.0F, maxHeight * breath);
          UiTextBatch.rect(x + i * (BAR_WIDTH + BAR_GAP), bottom - height, BAR_WIDTH, height, 0.65F,
             AccentUtil.of(ThemeManager.isLightBackground() ? AccentUtil.WHITE : AccentUtil.TEXT_PRIMARY, lit ? 218.0 : 46.0));
      }
   }

   private float linkWidth() {
      return BAR_WIDTH * 4.0F + BAR_GAP * 3.0F;
   }

   private Notification activeNotification() {
      return DynamicIslandNotificationQueue.current();
   }

   private void updateEqualizer(float dt) {
      for (int i = 0; i < this.equalizer.length; i++) {
         this.equalizer[i] += this.equalizerSpeed[i] * dt;
         if (this.equalizer[i] <= EQ_MIN[i] || this.equalizer[i] >= 9.0F) {
            this.equalizer[i] = Math.clamp(this.equalizer[i], EQ_MIN[i], 9.0F);
            float direction = this.equalizerSpeed[i] < 0.0F ? 1.0F : -1.0F;
            this.equalizerSpeed[i] = direction * (1.5F + ThreadLocalRandom.current().nextFloat() * 3.5F);
         }
      }
   }

   private enum Kind {
      IDLE,
      MUSIC,
      NOTIFICATION
   }

   private record State(Kind kind, String text, float width, int markerColor) {
   }
}
