package tech.templar.ui;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.Locale;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.HudIconGlyphs;
import tech.templar.render.MsdfIconRenderer;
import tech.templar.render.TextureIdResolver;
import tech.templar.render.UiTextBatch;
import tech.templar.render.core.Color;
import tech.templar.util.text.InkBound;
import tech.templar.util.player.WindowsMediaSessionReader;

public final class MusicBarElement extends Element {
   public static final float CARD_W = 228.0F;
   public static final float CARD_H = 72.0F;
   public static final float PAD = 8.0F;
   public static final float ART = 46.0F;
   public static final float ART_Y = 10.0F;
   public static final float TEXT_X = PAD + ART + 9.0F;
   public static final float BAR_Y = 64.0F;
   public static final float BAR_H = 3.0F;
   public static final float CONTROL_Y = 40.0F;
   public static final float CONTROL_SIZE = 18.0F;
   public static final float CONTROL_GAP = 3.0F;
   public static final float CONTROLS_W = CONTROL_SIZE * 3.0F + CONTROL_GAP * 2.0F;
   public static final float CONTROLS_X = CARD_W - PAD - CONTROLS_W;
   public static final int MAX_ARTWORK_BYTES = 8 * 1024 * 1024;
   public String queuedTrackKey;
   public boolean artworkQueued;
   public String textureTrackKey;
   public Identifier artworkId;
   public DynamicTexture artworkTexture;
   public int artworkTextureId = -1;
   private int artworkHash;
   private int queuedArtworkHash;

   public MusicBarElement() {
      super("musicbar", 20.0F, 130.0F);
   }

   @Override
   public float[] defaultPosition(int screenWidth, int screenHeight) {
      return new float[]{18.0F, screenHeight * 0.68F};
   }

   @Override
   public boolean isHovered(double mouseX, double mouseY) {
      float scale = HudManager.getHudScale();
      float drawnX = this.getX() * scale;
      float drawnY = this.getY() * scale;
      return mouseX >= drawnX && mouseX <= drawnX + this.getWidth()
         && mouseY >= drawnY && mouseY <= drawnY + this.getHeight();
   }

   @Override
   public void onRender() {
      WindowsMediaSessionReader.Snapshot snapshot = WindowsMediaSessionReader.INSTANCE.snapshot();
      boolean preview = !snapshot.active();
      if (preview) {
         if (!HudManager.isEditorOpen()) {
            this.setWidth(0.0F);
            this.setHeight(0.0F);
            this.releaseArtwork();
            this.queuedTrackKey = null;
            this.artworkQueued = false;
            this.textureTrackKey = null;
            return;
         }
         this.releaseArtwork();
         this.queuedTrackKey = null;
         this.artworkQueued = false;
         this.textureTrackKey = null;
      }

       this.setSize(CARD_W, CARD_H);
       float x = this.getX();
       float y = this.getY();
      if (!preview) {
         this.updateArtwork(snapshot);
      }

      UiTextBatch.panel(x, y, CARD_W, CARD_H, 10.0F);
      float artX = x + PAD;
      float artY = y + ART_Y;
      UiTextBatch.rect(artX, artY, ART, ART, 7.0F, UiTextBatch.panelBgSoft());
      if (this.artworkTextureId != -1) {
         UiTextBatch.submitRoundedTexture(this.artworkTextureId, artX, artY, ART, ART, 7.0F, Color.of(255, 255, 255, 255), 0.0F, 0.0F, 1.0F, 1.0F, false);
      } else {
         this.drawMusicPlaceholder(artX, artY);
      }

       Font sourceFont = FontRegistry.sfmedium(9);
      Font titleFont = FontRegistry.sfbold(12);
      Font artistFont = FontRegistry.sfregular(10);
      Font timeFont = FontRegistry.sfregular(9);
      float textX = x + TEXT_X;
      float textW = CARD_W - TEXT_X - PAD;
        String sourceIdentity = preview ? "Music Bar" : snapshot.source();
        String source = sourceLabel(sourceIdentity);
      String title = preview ? "Включи музыку" : snapshot.title().isBlank() ? "Неизвестный трек" : snapshot.title();
      String artist = preview ? "Здесь появится трек" : snapshot.artist().isBlank() ? "Неизвестный исполнитель" : snapshot.artist();
        float sourceW = Math.min(textW * 0.52F, UiTextBatch.textWidth(sourceFont, source) + 20.0F);
        source = this.fit(sourceFont, source, sourceW - 18.0F);
       title = this.fit(titleFont, title, Math.max(28.0F, textW - sourceW - 7.0F));
       artist = this.fit(artistFont, artist, preview ? textW : textW - CONTROLS_W - 5.0F);
       float sourceX = textX + textW - sourceW;
        float badgeY = y + 12.0F;
        UiTextBatch.rect(sourceX, badgeY, sourceW, 15.0F, 4.0F, tech.templar.util.render.AccentUtil.accentSurface(210.0));
         this.drawSourceIcon(sourceIdentity, sourceX + 8.0F, badgeY + 7.5F, sourceFont);
        UiTextBatch.text(sourceFont, source, sourceX + 15.0F, UiTextBatch.centerY(sourceFont, badgeY, 15.0F),
           tech.templar.util.render.AccentUtil.accentText(245.0));
       UiTextBatch.text(titleFont, title, textX, UiTextBatch.centerY(titleFont, y + 12.0F, 15.0F), UiTextBatch.white(255.0));
       UiTextBatch.text(artistFont, artist, textX, y + 32.0F, UiTextBatch.dim(220.0));

      float progress;
      String time;
      if (preview) {
         progress = 0.32F;
         time = "0:00 / 0:00";
      } else {
         float duration = (float)snapshot.durationSeconds();
         float position = (float)Math.min(snapshot.positionSeconds(), duration > 0.0F ? duration : Float.MAX_VALUE);
         time = formatTime(position) + " / " + formatTime(duration);
         progress = duration > 0.0F ? Math.clamp(position / duration, 0.0F, 1.0F) : 0.0F;
      }
      UiTextBatch.text(timeFont, time, textX, y + 44.0F, UiTextBatch.dim(195.0));
      if (!preview) {
         this.drawControls(x, y, snapshot.durationSeconds() > 0.0);
      }
      float barX = x + PAD;
      float barW = CARD_W - PAD * 2.0F;
      UiTextBatch.rect(barX, y + BAR_Y, barW, BAR_H, BAR_H * 0.5F, UiTextBatch.outline(65.0));
      if (progress > 0.0F) {
         UiTextBatch.rect(barX, y + BAR_Y, barW * progress, BAR_H, BAR_H * 0.5F, UiTextBatch.accent(255.0));
      }
   }

   @Override
   public boolean contentClick(double mouseX, double mouseY) {
      WindowsMediaSessionReader.Snapshot snapshot = WindowsMediaSessionReader.INSTANCE.snapshot();
      if (!snapshot.active()) {
         return false;
      }
      WindowsMediaSessionReader reader = WindowsMediaSessionReader.INSTANCE;

      float scale = HudManager.getHudScale();
      float localX = (float)(mouseX / scale - this.getX());
      float localY = (float)(mouseY / scale - this.getY());
      if (localY >= CONTROL_Y - 2.0F && localY <= CONTROL_Y + CONTROL_SIZE + 2.0F) {
         for (int i = 0; i < 3; i++) {
            float controlX = controlX(i);
            if (localX >= controlX && localX <= controlX + CONTROL_SIZE) {
                if (i == 1) {
                  if (!reader.trackStoppedByUser()) {
                     reader.stopPlayback();
                  }
               } else if (snapshot.durationSeconds() > 0.0) {
                  double offset = i == 0 ? -10.0 : 10.0;
                  reader.seekTo(Math.clamp(snapshot.positionSeconds() + offset, 0.0, snapshot.durationSeconds()));
               }
               return true;
            }
         }
      }

      float barStart = PAD;
      float barEnd = CARD_W - PAD;
      if (snapshot.durationSeconds() > 0.0 && localY >= BAR_Y - 4.0F && localY <= BAR_Y + BAR_H + 4.0F
          && localX >= barStart && localX <= barEnd) {
         double fraction = Math.clamp((localX - barStart) / (barEnd - barStart), 0.0F, 1.0F);
         WindowsMediaSessionReader.INSTANCE.seekTo(snapshot.durationSeconds() * fraction);
         return true;
      }
      return false;
   }

   private void drawControls(float x, float y, boolean canSeek) {
      Font iconFont = FontRegistry.icons(13);
      WindowsMediaSessionReader reader = WindowsMediaSessionReader.INSTANCE;
      Minecraft mc = Minecraft.getInstance();
      double windowX = mc.mouseHandler.xpos();
      double windowY = mc.mouseHandler.ypos();
      float scale = HudManager.getHudScale();
      float mouseX = (float)(windowX * mc.getWindow().getWidth()
         / Math.max(1, mc.getWindow().getScreenWidth()) / scale - this.getX());
      float mouseY = (float)(windowY * mc.getWindow().getHeight()
         / Math.max(1, mc.getWindow().getScreenHeight()) / scale - this.getY());
      String tooltip = null;
      float tooltipCenterX = 0.0F;
      boolean stopped = reader.trackStoppedByUser();
      for (int i = 0; i < 3; i++) {
         float controlX = controlX(i);
         boolean enabled = i == 1 ? !stopped : canSeek;
         boolean hovered = enabled && mouseX >= controlX && mouseX <= controlX + CONTROL_SIZE
            && mouseY >= CONTROL_Y && mouseY <= CONTROL_Y + CONTROL_SIZE;
         UiTextBatch.rect(x + controlX, y + CONTROL_Y, CONTROL_SIZE, CONTROL_SIZE, 5.0F,
            hovered ? UiTextBatch.accent(76.0) : UiTextBatch.panelBgSoft());
         String glyph = switch (i) {
            case 0 -> HudIconGlyphs.REPLAY_10;
            case 1 -> stopped ? HudIconGlyphs.CHECK : HudIconGlyphs.STOP;
            default -> HudIconGlyphs.FORWARD_10;
         };
         String hint = switch (i) {
            case 0 -> "Назад на 10 сек";
            case 1 -> stopped ? "Трек остановлен" : "Остановить трек";
            default -> "Вперёд на 10 сек";
         };
         InkBound ink = iconFont.getGlyphInkBounds(glyph.charAt(0));
         UiTextBatch.text(iconFont, glyph, ink.centeredX(x + controlX + CONTROL_SIZE * 0.5F),
            ink.centeredY(y + CONTROL_Y + CONTROL_SIZE * 0.5F),
            UiTextBatch.white(enabled ? hovered ? 255.0 : 220.0 : 90.0));
         if (hovered) {
            tooltip = hint;
            tooltipCenterX = x + controlX + CONTROL_SIZE * 0.5F;
         }
      }

      if (tooltip != null) {
         Font tooltipFont = FontRegistry.sfmedium(9);
         float tooltipWidth = UiTextBatch.textWidth(tooltipFont, tooltip) + 14.0F;
         float tooltipX = Math.clamp(tooltipCenterX - tooltipWidth * 0.5F, x + PAD, x + CARD_W - PAD - tooltipWidth);
         float tooltipY = y - 21.0F;
         UiTextBatch.rect(tooltipX, tooltipY, tooltipWidth, 17.0F, 5.0F, UiTextBatch.panelBgSoft());
         UiTextBatch.text(tooltipFont, tooltip, tooltipX + 7.0F,
            UiTextBatch.centerY(tooltipFont, tooltipY, 17.0F), UiTextBatch.white(240.0));
      }
   }

   private static float controlX(int index) {
      return CONTROLS_X + index * (CONTROL_SIZE + CONTROL_GAP);
   }

   public void drawMusicPlaceholder(float x, float y) {
      float centerX = x + ART * 0.5F;
      float centerY = y + ART * 0.5F;
      UiTextBatch.rect(centerX - 9.0F, centerY - 5.0F, 3.0F, 10.0F, 1.5F, UiTextBatch.accent(205.0));
      UiTextBatch.rect(centerX - 3.0F, centerY - 9.0F, 3.0F, 18.0F, 1.5F, UiTextBatch.accent(255.0));
      UiTextBatch.rect(centerX + 3.0F, centerY - 7.0F, 3.0F, 14.0F, 1.5F, UiTextBatch.accent(225.0));
      UiTextBatch.rect(centerX + 9.0F, centerY - 3.0F, 3.0F, 6.0F, 1.5F, UiTextBatch.accent(190.0));
   }

   private void drawSourceIcon(String source, float centerX, float centerY, Font font) {
      String normalized = source.toLowerCase(Locale.ROOT);
      MsdfIconRenderer.Icon icon;
      int color;
      if (normalized.contains("youtube")) {
         icon = MsdfIconRenderer.Icon.YOUTUBE;
         color = 0xFFFF3333;
      } else if (normalized.contains("yandex") || normalized.contains("яндекс")) {
         boolean music = normalized.contains("music") || normalized.contains("музык");
         icon = music ? MsdfIconRenderer.Icon.YANDEX_MUSIC : MsdfIconRenderer.Icon.YANDEX;
         color = music ? 0xFFFFCA28 : 0xFFFF4545;
      } else if (normalized.contains("spotify")) {
         icon = MsdfIconRenderer.Icon.SPOTIFY;
         color = 0xFF1DB954;
      } else if (normalized.contains("chrome")) {
          if (MsdfIconRenderer.submitChrome(centerX - 6.5F, centerY - 6.5F, 13.0F)) {
             return;
          }
         icon = MsdfIconRenderer.Icon.MUSIC;
         color = 0xFF4285F4;
      } else if (normalized.contains("edge")) {
         icon = MsdfIconRenderer.Icon.EDGE;
         color = 0xFF20B8A8;
      } else if (normalized.contains("firefox")) {
         icon = MsdfIconRenderer.Icon.FIREFOX;
         color = 0xFFFF7A24;
      } else if (normalized.contains("brave")) {
         icon = MsdfIconRenderer.Icon.BRAVE;
         color = 0xFFFB542B;
      } else if (normalized.contains("opera")) {
         icon = MsdfIconRenderer.Icon.OPERA;
         color = 0xFFFF1B2D;
      } else {
         icon = MsdfIconRenderer.Icon.MUSIC;
         color = ThemeManager.primary();
      }
      MsdfIconRenderer.submitIcon(icon, centerX, centerY, 13.0F, Color.ofRGBA(color));
   }

   public static String sourceLabel(String source) {
      String normalized = source.toLowerCase(Locale.ROOT);
      if (normalized.contains("youtube")) return "YouTube";
      if (normalized.contains("yandex") || normalized.contains("яндекс")) {
         return normalized.contains("music") || normalized.contains("музык") ? "Я.Музыка" : "Яндекс";
      }
      if (normalized.contains("chrome")) return "Chrome";
      if (normalized.contains("spotify")) return "Spotify";
      if (normalized.contains("edge")) return "Edge";
      return source;
   }

   public String fit(Font font, String value, float maxWidth) {
      if (UiTextBatch.textWidth(font, value) <= maxWidth) {
         return value;
      }

      String shortened = value;
      while (shortened.length() > 1 && UiTextBatch.textWidth(font, shortened + "…") > maxWidth) {
         shortened = shortened.substring(0, shortened.length() - 1);
      }
      return shortened + "…";
   }

   public void updateArtwork(WindowsMediaSessionReader.Snapshot snapshot) {
      String key = snapshot.trackKey();
      byte[] bytes = snapshot.artwork();
      int hash = Arrays.hashCode(bytes);
      if (key.equals(this.textureTrackKey) && hash == this.artworkHash) {
         return;
      }
      if (bytes == null || bytes.length == 0) {
         if (!key.equals(this.textureTrackKey)) {
            this.releaseArtwork();
            this.textureTrackKey = key;
            this.artworkHash = 0;
         }
         return;
      }
      if (key.equals(this.queuedTrackKey) && hash == this.queuedArtworkHash && this.artworkQueued) return;
      this.queuedTrackKey = key;
      this.artworkQueued = true;
      this.queuedArtworkHash = hash;
      String expectedKey = key;
      Minecraft.getInstance().execute(() -> {
          if (!this.artworkQueued || !expectedKey.equals(this.queuedTrackKey) || hash != this.queuedArtworkHash) {
            return;
         }
         this.artworkQueued = false;
         this.releaseArtwork();
          this.textureTrackKey = expectedKey;
          this.artworkHash = hash;
         if (bytes == null || bytes.length == 0 || bytes.length > MAX_ARTWORK_BYTES) {
            return;
         }

         NativeImage image = null;
         try {
            image = NativeImage.read(bytes);
            if (image.getWidth() < 1 || image.getHeight() < 1 || image.getWidth() > 2048 || image.getHeight() > 2048) {
               image.close();
               return;
            }
             DynamicTexture texture = new DynamicTexture(() -> "Templar music artwork", image);
             texture.upload();
            image = null;
            Identifier id = Identifier.fromNamespaceAndPath("templar", "music/artwork");
            Minecraft.getInstance().getTextureManager().register(id, texture);
            this.artworkTexture = texture;
            this.artworkId = id;
            this.artworkTextureId = TextureIdResolver.id(texture);
         } catch (IOException | RuntimeException error) {
            if (image != null) {
               image.close();
            }
         }
      });
   }

   public void releaseArtwork() {
      if (this.artworkId != null) {
         Minecraft.getInstance().getTextureManager().release(this.artworkId);
      } else if (this.artworkTexture != null) {
         this.artworkTexture.close();
      }
      this.artworkId = null;
      this.artworkTexture = null;
      this.artworkTextureId = -1;
   }

   public static String formatTime(double seconds) {
      long total = Double.isFinite(seconds) ? Math.max(0L, (long)seconds) : 0L;
      return String.format(Locale.ROOT, "%d:%02d", total / 60L, total % 60L);
   }
}
