package tech.templar.ui;
import tech.templar.util.text.ClientText;
import tech.templar.render.core.Color;
import tech.templar.render.particle.Particle;
import tech.templar.render.particle.ParticleEditorBootstrap;
import tech.templar.render.Batch;
import tech.templar.render.BlurAware;
import tech.templar.render.BlurBatch;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.TextureIdResolver;
import tech.templar.util.render.AccentUtil;
import tech.templar.util.render.Rects;
import tech.templar.util.world.Style;
import tech.templar.util.text.Texts;
import tech.templar.world.Path;

import com.ferra13671.gltextureutils.atlas.TextureBorder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;

public class Screen extends net.minecraft.client.gui.screens.Screen implements BlurAware {
   public static final TextureBorder FULL_UV = new TextureBorder(0.0F, 0.0F, 1.0F, 1.0F);
   public static final float PANEL_W = 660.0F;
   public static final float CARD = 96.0F;
   public static final float CARD_GAP_X = 26.0F;
   public static final float CARD_GAP_Y = 14.0F;
   public static final int COLUMNS = 5;
   public static final int VISIBLE_ROWS = 3;
   public final ParticleEditorBootstrap owner;
   public float anim;
   public String flash = "";
   public long flashUntil;
   public int scrollRow;
   public final float[][] deleteZones = new float[15][3];
   public final List<Style> zoneStyles = new ArrayList<>();
   public int hoveredDelete = -1;

   public Screen(ParticleEditorBootstrap owner) {
      super(Component.literal("particle loader"));
      this.owner = owner;
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void extractBackground(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
   }

   public void onFilesDrop(List<java.nio.file.Path> paths) {
      int imported = this.owner.importFiles(paths);
      this.flash = imported > 0 ? ClientText.label("Загружено: ") + imported : ClientText.label("В дропе не было PNG-файлов");
      this.flashUntil = System.currentTimeMillis() + 2500L;
   }

   public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && this.hoveredDelete >= 0 && this.hoveredDelete < this.zoneStyles.size()) {
         Style style = this.zoneStyles.get(this.hoveredDelete);
         this.owner.deleteStyle(style);
         this.flash = ClientText.label("Удалено: ") + style.name();
         this.flashUntil = System.currentTimeMillis() + 2500L;
         return true;
      } else {
         return super.mouseClicked(event, doubleClick);
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      int rows = this.totalRows();
      if (rows > 3) {
         this.scrollRow = this.scrollRow - (int)Math.signum(vertical);
         this.scrollRow = Math.max(0, Math.min(rows - 3, this.scrollRow));
         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
      }
   }

   public void onClose() {
      super.onClose();
      this.owner.screenClosed();
   }

   public int totalRows() {
      return totalRows(Particle.customStyles().size());
   }

   public static int totalRows(int styleCount) {
      return Math.max(1, (styleCount + 5 - 1) / 5);
   }

   public void renderScreen() {
      this.anim = Math.min(1.0F, this.anim + 0.14F);
      float time = (float)(System.currentTimeMillis() % 100000L) / 1000.0F;
      List<Style> styles = Particle.customStyles();
      int rows = totalRows(styles.size());
      int shownRows = Math.min(rows, 3);
      this.scrollRow = Math.max(0, Math.min(Math.max(0, rows - 3), this.scrollRow));
      float gridH = shownRows * 110.0F;
      float panelH = 168.0F + gridH + 46.0F;
      float cx = mc.getWindow().getScreenWidth() / 2.0F;
      float cy = mc.getWindow().getScreenHeight() / 2.0F;
      float x = cx - 330.0F;
      float y = cy - panelH / 2.0F;
      float mouseX = (float)mc.mouseHandler.xpos();
      float mouseY = (float)mc.mouseHandler.ypos();
      if (this.anim > 0.25F) {
         new BlurBatch(BlurAware.blurProvider()).rectSized(x, y, 660.0F, panelH, 12.0F).build().tryDraw().close();
      }

      try (Rects rects = new Rects()) {
         rects.rectSizedColor(x, y, 660.0F, panelH, 12.0F, AccentUtil.bg(240.0F * this.anim));
         float zoneY = y + 58.0F;
         float pulse = 0.72F + 0.28F * (float)Math.sin(time * 2.2F);
         rects.rectSizedColor(x + 18.0F, zoneY, 624.0F, 92.0F, 14.0F, AccentUtil.accent((int)(46.0F + 40.0F * pulse) * this.anim));
         rects.rectSizedColor(x + 21.0F, zoneY + 3.0F, 618.0F, 86.0F, 12.0F, AccentUtil.bg(215.0F * this.anim));
         this.zoneStyles.clear();
         this.hoveredDelete = -1;
         int hoveredCard = -1;
         float gridW = 584.0F;
         float gridX = cx - gridW / 2.0F;
         float gridY = zoneY + 108.0F;
         int first = this.scrollRow * 5;
         int last = Math.min(styles.size(), (this.scrollRow + shownRows) * 5);

         for (int i = first; i < last; i++) {
            int cell = i - first;
            float cardX = gridX + cell % 5 * 122.0F;
            float cardY = gridY + cell / 5 * 110.0F;
            boolean cardHover = mouseX >= cardX && mouseX <= cardX + 96.0F && mouseY >= cardY && mouseY <= cardY + 96.0F;
            if (cardHover) {
               hoveredCard = i;
            }

            if (cardHover) {
               rects.rectSizedColor(cardX - 2.0F, cardY - 2.0F, 100.0F, 100.0F, 14.0F, AccentUtil.accent(170.0F * this.anim));
            }

            rects.rectSizedColor(
               cardX, cardY, 96.0F, 96.0F, 12.0F, cardHover ? AccentUtil.accentSurface(200.0F * this.anim) : AccentUtil.accentSurface(120.0F * this.anim)
            );
            float ds = 17.0F;
            float dx = cardX + 96.0F - ds - 5.0F;
            float dy = cardY + 5.0F;
            boolean delHover = mouseX >= dx - 2.0F && mouseX <= dx + ds + 2.0F && mouseY >= dy - 2.0F && mouseY <= dy + ds + 2.0F;
            if (delHover) {
               this.hoveredDelete = cell;
            }

            float[] deleteZone = this.deleteZones[cell];
            deleteZone[0] = dx;
            deleteZone[1] = dy;
            deleteZone[2] = ds;
            this.zoneStyles.add(styles.get(i));
            rects.rectSizedColor(
               dx, dy, ds, ds, ds / 2.0F, delHover ? Color.of(235, 75, 85, (int)(240.0F * this.anim)) : Color.of(20, 22, 34, (int)(185.0F * this.anim))
            );
         }

         if (rows > 3) {
            float barX = x + 660.0F - 12.0F;
            float barH = gridH - 14.0F;
            rects.rectSizedColor(barX, gridY, 4.0F, barH, 2.0F, AccentUtil.bg(160.0F * this.anim));
            float thumbH = barH * (3.0F / rows);
            float thumbY = gridY + (barH - thumbH) * ((float)this.scrollRow / (rows - 3));
            rects.rectSizedColor(barX, thumbY, 4.0F, thumbH, 2.0F, AccentUtil.accent(210.0F * this.anim));
         }

         rects.build().tryDraw().close();
         Color previewTint = null;

         for (int i = first; i < last; i++) {
            int texId = this.textureId(styles.get(i));
            if (texId != -1) {
               if (previewTint == null) {
                  previewTint = Color.of(255, 255, 255, (int)(255.0F * this.anim));
               }

               int cell = i - first;
               float cardX = gridX + cell % 5 * 122.0F;
               float cardY = gridY + cell / 5 * 110.0F;
               new Batch().setTexture(texId).rectSizedColor(cardX + 17.0F, cardY + 8.0F, 62.0F, 62.0F, previewTint, FULL_UV).build().tryDraw().close();
            }
         }

         Font title = FontRegistry.sfbold(26);
         Font body = FontRegistry.sfbold(17);
         Font small = FontRegistry.sfbold(15);
         Font nameFont = FontRegistry.sfbold(14);
         Font iconFont = FontRegistry.icons(12);
         Font zoneIconFont = FontRegistry.icons(34);
         float iconFontHeight = iconFont.getTextHeight();

         try (Texts text = new Texts(body)) {
            text.text(new PickerTitle(ClientText.label("Кастомные частицы"), cx, y + 18.0F).withFont(title).withColor(rgba(255, 255, 255, 245.0F * this.anim)).centered());
            if (!styles.isEmpty()) {
               text.text(
                  new PickerTitle(styles.size() + ClientText.label(" шт."), x + 660.0F - 40.0F, y + 22.0F)
                     .withFont(small)
                     .withColor(rgba(150, 158, 182, 200.0F * this.anim))
                     .centered()
               );
            }

            text.text(
               new PickerTitle("\uf09b", x + 52.0F, zoneY + 46.0F - zoneIconFont.getTextHeight() / 2.0F)
                  .withFont(zoneIconFont)
                  .withColor(AccentUtil.accent((int)(200.0F * this.anim)))
                  .centered()
            );
            float tutX = cx + 16.0F;
            text.text(
               new PickerTitle(ClientText.label("1)  Перетащи PNG из проводника прямо в это окно"), tutX, zoneY + 12.0F)
                  .withFont(body)
                  .withColor(rgba(255, 255, 255, 255.0F * this.anim))
                  .centered()
            );
            text.text(
               new PickerTitle(ClientText.label("2)  Стиль сам появится в списке «Стиль» у Particles / WorldParticles"), tutX, zoneY + 38.0F)
                  .withFont(small)
                  .withColor(rgba(200, 207, 228, 255.0F * this.anim))
                  .centered()
            );
            text.text(
               new PickerTitle(ClientText.label("3)  Или просто кинь PNG в папку templar/particles — подхватится само"), tutX, zoneY + 62.0F)
                  .withFont(small)
                  .withColor(rgba(200, 207, 228, 255.0F * this.anim))
                  .centered()
            );

            for (int i = first; i < last; i++) {
               int cell = i - first;
               float cardX = gridX + cell % 5 * 122.0F;
               float cardY = gridY + cell / 5 * 110.0F;
               String name = styles.get(i).name();
               if (name.length() > 12) {
                  name = name.substring(0, 11) + "..";
               }

               boolean cardHover = i == hoveredCard;
               text.text(
                  new PickerTitle(name, cardX + 48.0F, cardY + 96.0F - 19.0F)
                     .withFont(nameFont)
                     .withColor(cardHover ? rgba(255, 255, 255, 250.0F * this.anim) : rgba(205, 212, 232, 225.0F * this.anim))
                     .centered()
               );
               float[] z = this.deleteZones[i - first];
               text.text(
                  new PickerTitle("\ue5cd", z[0] + z[2] / 2.0F, z[1] + z[2] / 2.0F - iconFontHeight / 2.0F)
                     .withFont(iconFont)
                     .withColor(rgba(255, 255, 255, 235.0F * this.anim))
                     .centered()
               );
            }

            if (styles.isEmpty()) {
               text.text(
                  new PickerTitle(ClientText.label("Пока пусто — закинь первую PNG"), cx, gridY + 48.0F - 10.0F)
                     .withFont(body)
                     .withColor(rgba(200, 207, 228, 255.0F * this.anim))
                     .centered()
               );
            }

            if (System.currentTimeMillis() < this.flashUntil && !this.flash.isEmpty()) {
               text.text(new PickerTitle(this.flash, cx, y + panelH - 30.0F).withFont(body).withColor(AccentUtil.accent(240.0F * this.anim)).centered());
            } else {
               String hint = rows > 3 ? ClientText.label("колесо — прокрутка    ESC — закрыть") : ClientText.label("ESC — закрыть");
               text.text(new PickerTitle(hint, cx, y + panelH - 28.0F).withFont(small).withColor(rgba(170, 178, 200, 230.0F * this.anim)).centered());
            }

            text.build().tryDraw().close();
         }
      }
   }

   public static Color rgba(int r, int g, int b, float alpha) {
      return Color.of(r, g, b, (int)Math.clamp(alpha, 0.0F, 255.0F));
   }

   public int textureId(Style style) {
      try {
         AbstractTexture loaded = mc.getTextureManager().getTexture(style.id());
         return TextureIdResolver.id(loaded);
      } catch (Throwable throwable) {
         return -1;
      }
   }
}
