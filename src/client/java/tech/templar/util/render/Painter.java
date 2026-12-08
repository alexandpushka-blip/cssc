package tech.templar.util.render;
import tech.templar.util.math.Geometry;
import tech.templar.util.text.FallbackLabel;
import tech.templar.util.text.TextWidthCache;
import tech.templar.util.text.Texts;
import tech.templar.util.ui.Entry;
import tech.templar.util.ui.ScrollbarThumb;
import tech.templar.render.core.Color;
import tech.templar.render.BlockTextureCache;
import tech.templar.render.Font;
import tech.templar.render.FontRegistry;
import tech.templar.render.IconRenderer;
import tech.templar.render.Outlines;
import tech.templar.base.setting.SettingsText;
import tech.templar.ui.PauseMenuCapture;
import tech.templar.ui.PickerTitle;
import tech.templar.ui.Screen;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.scissor.ScissorRect;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.joml.Matrix4f;

public final class Painter implements AutoCloseable {
   public static final int ACCENT = -11371526;
   public static final int TEXT = -1184269;
   public static final int MUTED = -6052940;
   public static final int BUTTON_BACKGROUND = 1052951;
   public static final int FOOTER_BACKGROUND = -602926825;
   public final net.minecraft.client.gui.screens.Screen screen;
   public final float scale;
   public Rects shapes;
   public Texts labels;
   public Outlines outlines;
   public Strokes strokes;
   public final Matrix4f lineMatrix = new Matrix4f();
   public final Font regular;
   public final List<FallbackLabel> fallbackLabels = new ArrayList<>();

   public Painter(net.minecraft.client.gui.screens.Screen screen) {
      this.screen = screen;
      this.scale = (float)Minecraft.getInstance().getWindow().getScreenWidth() / Math.max(1, screen.width);
      this.regular = FontRegistry.sfregular(this.size(7.0F));
      this.allocateBatches();
   }

   public float scale() {
      return this.scale;
   }

   public static float measureText(net.minecraft.client.gui.screens.Screen screen, String text) {
      float scale = (float)Minecraft.getInstance().getWindow().getScreenWidth() / Math.max(1, screen.width);
      return TextWidthCache.width(FontRegistry.sfregular(Math.max(1, Math.round(7.0F * scale))), text) / scale;
   }

   public int size(float logical) {
      return Math.max(1, Math.round(logical * this.scale));
   }

   public void rect(float x, float y, float width, float height, float radius, int argb) {
      this.shapes.rectSizedColor(x * this.scale, y * this.scale, width * this.scale, height * this.scale, radius * this.scale, Color.ofRGBA(argb));
   }

   public void outline(float x, float y, float width, float height, float radius, float thickness, int color) {
      this.outlines
         .rectSized(x * this.scale, y * this.scale, width * this.scale, height * this.scale, radius * this.scale, thickness * this.scale, Color.ofRGBA(color));
   }

   public void line(float x1, float y1, float x2, float y2, float thickness, int color) {
      float dx = x2 - x1;
      float dy = y2 - y1;
      float length = (float)Math.hypot(dx, dy) * this.scale;
      this.lineMatrix.identity().translate(x1 * this.scale, y1 * this.scale, 0.0F).rotateZ((float)Math.atan2(dy, dx));
      float edge = thickness * this.scale + 0.8F;
      int soft = color & 16777215 | (color >>> 24) / 3 << 24;
      this.strokes.rectSizedColor(0.0F, -edge / 2.0F, length, edge, Color.ofRGBA(soft), this.lineMatrix);
      this.strokes.rectSizedColor(0.0F, -thickness * this.scale / 2.0F, length, thickness * this.scale, Color.ofRGBA(color), this.lineMatrix);
   }

   public void text(String text, float x, float y, float fontSize, int color, float maxWidth) {
      Font font = fontSize == 7.0F ? this.regular : FontRegistry.sfregular(this.size(fontSize));
      if (TextWidthCache.needed(font, text)) {
         this.fallbackLabels.add(new FallbackLabel(font, text, x * this.scale, y * this.scale, color, maxWidth * this.scale));
      } else {
         float sx = x * this.scale;
         PickerTitle command = new PickerTitle(text, sx, y * this.scale).withFont(font).withColor(Color.ofRGBA(color));
         if (maxWidth > 0.0F && font.getTextWidth(text) > maxWidth * this.scale) {
            command.withRightFade(sx + maxWidth * this.scale - 8.0F * this.scale, sx + maxWidth * this.scale);
         }

         this.labels.text(command);
      }
   }

   public void centered(String text, float centerX, float y, float fontSize, int color) {
      Font font = FontRegistry.sfregular(this.size(fontSize));
      if (TextWidthCache.needed(font, text)) {
         this.text(text, centerX - TextWidthCache.width(font, text) / this.scale / 2.0F, y, fontSize, color, 0.0F);
      } else {
         this.labels.text(new PickerTitle(text, centerX * this.scale, y * this.scale).withFont(font).withColor(Color.ofRGBA(color)).centered());
      }
   }

   public void centeredInBox(String text, float centerX, float centerY, float fontSize, int color) {
      if (!text.isEmpty()) {
         Font font = FontRegistry.sfregular(this.size(fontSize));
         this.centered(text, centerX, centerY - TextWidthCache.inkCenter(font, text) / this.scale, fontSize, color);
      }
   }

   public void icon(String icon, float x, float y, float size, int color) {
      if (!icon.isEmpty()) {
         if (!IconRenderer.draw(this, icon, x, y, size, color)) {
            this.labels.text(new PickerTitle(icon, x * this.scale, y * this.scale).withFont(FontRegistry.icons(this.size(size))).withColor(Color.ofRGBA(color)));
         }
      }
   }

   public void title(Component title, float x, float y) {
      Font font = FontRegistry.sfmedium(this.size(11.0F));
      if (TextWidthCache.needed(font, title.getString())) {
         this.fallbackLabels
            .add(new FallbackLabel(font, title.getString(), x * this.scale - TextWidthCache.width(font, title.getString()) / 2.0F, y * this.scale, -1184269, 0.0F));
      } else {
         this.labels.text(new PickerTitle(title, x * this.scale, y * this.scale).withFont(font).withColor(Color.ofRGBA(-1184269)).centered());
      }
   }

   public void category(Component label, float x, float y) {
      this.icon(
         label.getContents() instanceof TranslatableContents contents && contents.getKey().equals("templar.settings.quality") ? "\ue53b" : "\ue30c",
         x,
         y - 1.0F,
         9.0F,
         -6052940
      );
      this.text(label.getString(), x + 15.0F, y, 7.0F, -6052940, 0.0F);
   }

   public void row(More row, float mouseX, float mouseY, float dt, boolean chrome) {
      this.row(row, mouseX, mouseY, dt, chrome, false);
   }

   public void footer(More row, float mouseX, float mouseY, float dt) {
      this.row(row, mouseX, mouseY, dt, false, true);
   }

   public void row(More row, float mouseX, float mouseY, float dt, boolean chrome, boolean footer) {
      if (row.visible) {
         Entry entry = row.entry;
         row.active = entry.enabled.getAsBoolean();
         float target = row.active
               && mouseX >= row.getX()
               && mouseX < row.getX() + row.getWidth()
               && mouseY >= row.getY()
               && mouseY < row.getY() + row.getHeight()
            ? 1.0F
            : 0.0F;
         boolean reduced = (Double)Minecraft.getInstance().options.screenEffectScale().get() <= 0.01;
         float rate = reduced ? 1.0F : 1.0F - (float)Math.exp(-dt * 18.0F);
         row.hover = row.hover + (target - row.hover) * rate;
         float on = entry.isOn() ? 1.0F : 0.0F;
         if (!row.initializedAnimation) {
            row.toggle = on;
            row.initializedAnimation = true;
         }

         row.toggle = row.toggle + (on - row.toggle) * rate;
         float x = row.getX();
         float y = row.getY();
         float w = row.getWidth();
         float h = row.getHeight();
         int color = row.active ? -1184269 : -9013631;
         if (!chrome || row.hover > 0.01F) {
            int alpha = footer
               ? 220 + (int)(row.hover * 20.0F)
               : (chrome ? (int)(row.hover * 22.0F) : (Minecraft.getInstance().level == null ? 255 : 65 + (int)(row.hover * 25.0F)));
            this.rect(x, y, w, h, 2.0F, alpha << 24 | 1052951);
         }

         if (row.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            this.outline(x, y, w, h, 2.0F, 0.5F, -11371526);
         }

         if (entry.selected.getAsBoolean()) {
            this.rect(x, y, w, h, 2.0F, 626162682);
            this.outline(x, y, w, h, 2.0F, 0.5F, -11371526);
         }

         float labelX = x + 7.0F;
         if (!entry.icon.isEmpty()) {
            this.icon(entry.icon, labelX, y + (h - 9.0F) / 2.0F, 9.0F, -6052940);
            labelX += 16.0F;
         }

         float labelWidth = entry.slider()
            ? entry.delegate.getX() - labelX - 7.0F
            : (entry.cycling() ? entry.delegate.getX() - labelX - 6.0F : w - (labelX - x) - 6.0F);
         this.text(entry.displayLabel().getString(), labelX, y + (h - 8.0F) / 2.0F, 7.0F, color, labelWidth);
         if (entry.slider()) {
            float sx = entry.delegate.getX() + 4;
            float sy = y + h / 2.0F;
            float sw = entry.delegate.getWidth() - 8;
            float fraction = (float)Math.clamp(entry.fraction(), 0.0, 1.0);
            this.rect(sx, sy - 0.5F, sw, 1.0F, 0.5F, -12040108);
            this.rect(sx, sy - 0.5F, sw * fraction, 1.0F, 0.5F, row.active ? -11371526 : -9211008);
            this.rect(sx + sw * fraction - 2.5F, sy - 2.5F, 5.0F, 5.0F, 2.5F, row.active ? -1184269 : -7171424);
            this.rightAligned(entry.value(), x + w - 7.0F, y + (h - 8.0F) / 2.0F, row.valueWidth() - 9, color);
         } else if (entry.toggle()) {
            float tx = x + w - 22.0F;
            float ty = y + (h - 9.0F) / 2.0F;
            int track = row.active ? blend(-12566452, -11371526, row.toggle) : -12566452;
            this.rect(tx, ty, 18.0F, 9.0F, 4.5F, track);
            this.rect(tx + 1.9F + 9.0F * row.toggle, ty + 1.9F, 5.2F, 5.2F, 2.6F, row.active ? -1184269 : -6052940);
         } else if (entry.cycling()) {
            float sx = entry.delegate.getX();
            float controlWidth = entry.delegate.getWidth();
            this.icon("\ue314", sx + controlWidth - 25.0F, y + (h - 8.0F) / 2.0F, 8.0F, row.active ? -6052940 : -10132110);
            this.icon("\ue315", sx + controlWidth - 11.0F, y + (h - 8.0F) / 2.0F, 8.0F, row.active ? -6052940 : -10132110);
            this.rightAligned(entry.value(), sx + controlWidth - 30.0F, y + (h - 8.0F) / 2.0F, controlWidth - 34.0F, row.active ? -6052940 : -10132110);
         }
      }
   }

   public void centeredValue(String value, float center, float y, float available, int color) {
      Font font = this.regular;
      float fontSize = 7.0F;
      if (TextWidthCache.width(font, value) > available * this.scale) {
         fontSize = 6.5F;
         font = FontRegistry.sfregular(this.size(fontSize));
      }

      String fitted = this.fit(value, font, available);
      this.centered(fitted, center, y, fontSize, color);
   }

   public String fit(String value, Font font, float available) {
      String fitted = value;

      while (!fitted.isEmpty() && TextWidthCache.width(font, fitted) > available * this.scale) {
         fitted = fitted.substring(0, fitted.offsetByCodePoints(fitted.length(), -1));
      }

      if (!fitted.equals(value)) {
         while (!fitted.isEmpty() && TextWidthCache.width(font, fitted + "…") > available * this.scale) {
            fitted = fitted.substring(0, fitted.offsetByCodePoints(fitted.length(), -1));
         }

         fitted = fitted + "…";
      }

      return fitted;
   }

   public void rightAligned(String value, float right, float y, float available, int color) {
      float fontSize = 7.0F;
      Font font = this.regular;
      if (TextWidthCache.width(font, value) > available * this.scale) {
         fontSize = 6.5F;
         font = FontRegistry.sfregular(this.size(fontSize));
      }

      String fitted = this.fit(value, font, available);
      this.text(fitted, right - TextWidthCache.width(font, fitted) / this.scale, y, fontSize, color, 0.0F);
   }

   public void tab(More row, String id, boolean selected, float mouseX, float mouseY, float dt) {
      if (row.visible) {
         boolean hovered = row.isMouseOver(mouseX, mouseY);
         if (hovered) {
            this.rect(row.getX(), row.getY(), row.getWidth(), row.getHeight(), 2.0F, 404495398);
         }

         String label = row.entry.displayLabel().getString();
         float total = TextWidthCache.width(this.regular, label) / this.scale + 17.0F;
         float x = row.getX() + (row.getWidth() - total) / 2.0F;
         BlockTextureCache.draw(this, id, x, row.getY() + 4, 12.0F);
         this.text(label, x + 17.0F, row.getY() + 6, 7.0F, -1184269, row.getWidth() - 20);
         if (selected) {
            float width = Math.min(71, row.getWidth() - 8);
            this.rect(row.getX() + (row.getWidth() - width) / 2.0F, row.getY() + row.getHeight(), width, 1.0F, 0.0F, -11371526);
         }

         if (row.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            this.outline(row.getX(), row.getY(), row.getWidth(), row.getHeight(), 2.0F, 0.5F, -11371526);
         }
      }
   }

   public static int blend(int first, int second, float t) {
      int r = (int)((first >> 16 & 0xFF) * (1.0F - t) + (second >> 16 & 0xFF) * t);
      int g = (int)((first >> 8 & 0xFF) * (1.0F - t) + (second >> 8 & 0xFF) * t);
      int b = (int)((first & 0xFF) * (1.0F - t) + (second & 0xFF) * t);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   public void search(EditBox field, More clear, float mouseX, float mouseY, float dt) {
      this.icon("\ue8b6", field.getX(), field.getY() + 4, 9.0F, -6052940);
      String value = field.getValue();
      float x = field.getX() + 15;
      float y = field.getY() + 4;
      float available = field.getWidth() - 16;
      this.text(value.isEmpty() ? SettingsText.search().getString() : value, x, y, 7.0F, value.isEmpty() ? -6052940 : -1184269, available);
      if (field.isFocused() && System.currentTimeMillis() % 1000L < 500L) {
         int cursor = Math.min(field.getCursorPosition(), value.length());
         float advance = Math.min(available, TextWidthCache.width(this.regular, value.substring(0, cursor)) / this.scale);
         this.rect(x + advance, y, 0.5F, 8.0F, 0.0F, -1184269);
      }

      if (field.isFocused()) {
         this.rect(field.getX() + 15, field.getY() + field.getHeight(), available, 0.5F, 0.0F, -11371526);
      }

      if (!value.isEmpty()) {
         this.icon("\ue5cd", clear.getX() + 2, clear.getY() + 4, 8.0F, -6052940);
      }
   }

   public void clip(Geometry geometry) {
      this.flush();
      int x = Math.round(geometry.left() * this.scale);
      int top = Math.round(geometry.top() * this.scale);
      int width = Math.round(geometry.width() * this.scale);
      int height = Math.round(geometry.viewHeight() * this.scale);
      int screenHeight = Minecraft.getInstance().getWindow().getScreenHeight();
      CometRenderer.getScissorStack().push(new ScissorRect(x, screenHeight - top - height, width, height));
   }

   public void clip(ScreenRectangle rectangle) {
      this.flush();
      int left = Math.round(rectangle.left() * this.scale);
      int top = Math.round(rectangle.top() * this.scale);
      int width = Math.round(rectangle.width() * this.scale);
      int height = Math.round(rectangle.height() * this.scale);
      int screenHeight = Minecraft.getInstance().getWindow().getScreenHeight();
      CometRenderer.getScissorStack().push(new ScissorRect(left, screenHeight - top - height, width, height));
   }

   public void unclip() {
      this.flush();
      CometRenderer.getScissorStack().pop();
   }

   public void scrollbar(Geometry geometry, double amount, int contentHeight) {
      ScrollbarThumb bar = ScrollbarThumb.of(geometry, amount, contentHeight);
      this.rect(bar.x(), bar.top(), 1.5F, bar.trackHeight(), 0.75F, 541936986);
      this.rect(bar.x(), bar.thumbTop(), 1.5F, bar.thumbHeight(), 0.75F, -6052940);
   }

   public void input(EditBox field) {
      String value = field.getValue();
      String selected = field.getHighlighted();
      float x = field.getX();
      float y = field.getY() + 4;
      if (!selected.isEmpty()) {
         int start = value.indexOf(selected);
         if (start >= 0) {
            this.rect(
               x + TextWidthCache.width(this.regular, value.substring(0, start)) / this.scale,
               y - 1.0F,
               TextWidthCache.width(this.regular, selected) / this.scale,
               9.0F,
               0.0F,
               -2007860230
            );
         }
      }

      this.text(value, x, y, 7.0F, -1184269, field.getWidth());
      if (System.currentTimeMillis() % 1000L < 500L) {
         float cursor = TextWidthCache.width(this.regular, value.substring(0, Math.min(value.length(), field.getCursorPosition()))) / this.scale;
         this.rect(x + Math.min(cursor, field.getWidth()), y - 1.0F, 0.5F, 9.0F, 0.0F, -1184269);
      }
   }

   public void tooltip(List<More> rows, float mouseX, float mouseY) {
      for (More row : rows) {
         if (row.visible
            && !(mouseX < row.getX())
            && !(mouseX > row.getX() + row.getWidth())
            && !(mouseY < row.getY())
            && !(mouseY > row.getY() + row.getHeight())) {
            if (row.hover < 0.98F) {
               return;
            }

            Component message = PauseMenuCapture.tooltip(row.entry.delegate);
            String name = row.entry.displayLabel().getString();
            String value = row.entry.value();
            if (message == null) {
               float labelX = row.getX() + 7 + (row.entry.icon.isEmpty() ? 0 : 16);
               float labelSpace = !row.entry.slider() && !row.entry.cycling()
                  ? row.getWidth() - (labelX - row.getX()) - 6.0F
                  : row.entry.delegate.getX() - labelX - 7.0F;
               float valueSpace = row.entry.slider() ? row.valueWidth() - 9 : row.entry.delegate.getWidth() - 30;
               if (TextWidthCache.width(this.regular, name) <= labelSpace * this.scale
                  && (!row.entry.slider() && !row.entry.cycling() || TextWidthCache.width(this.regular, value) <= valueSpace * this.scale)) {
                  return;
               }
            }

            String text = message == null ? name + (value.isEmpty() ? "" : ": " + value) : message.getString();
            List<String> lines = PauseMenuCapture.wrap(text, this.regular, 200.0F * this.scale);
            float width = 0.0F;

            for (String line : lines) {
               width = Math.max(width, TextWidthCache.width(this.regular, line) / this.scale);
            }

            width = Math.min(210.0F, width + 12.0F);
            float height = lines.size() * 9 + 10;
            float x = Math.clamp(mouseX + 9.0F, 4.0F, Math.max(4.0F, this.screen.width - width - 4.0F));
            float y = Math.clamp(mouseY + 12.0F, 4.0F, Math.max(4.0F, this.screen.height - height - 4.0F));
            this.rect(x, y, width, height, 3.0F, -99215840);

            for (int i = 0; i < lines.size(); i++) {
               this.text(lines.get(i), x + 6.0F, y + 5.0F + i * 9, 7.0F, -1184269, width - 12.0F);
            }

            return;
         }
      }
   }

   public void flush() {
      this.finish();
      this.allocateBatches();
   }

   public void finish() {
      try {
         this.shapes.build().tryDraw();
         this.strokes.build().tryDraw();
         this.outlines.build().tryDraw();
         this.labels.build().tryDraw();
         this.drawFallbackLabels();
      } finally {
         this.close();
      }
   }

   public void allocateBatches() {
      try {
         this.shapes = new Rects();
         this.strokes = new Strokes();
         this.outlines = new Outlines();
         this.labels = new Texts(this.regular);
      } catch (RuntimeException | Error failure) {
         this.close();
         throw failure;
      }
   }

   @Override
   public void close() {
      try {
         if (this.shapes != null) {
            this.shapes.close();
         }
      } finally {
         try {
            if (this.strokes != null) {
               this.strokes.close();
            }
         } finally {
            try {
               if (this.outlines != null) {
                  this.outlines.close();
               }
            } finally {
               if (this.labels != null) {
                  this.labels.close();
               }

               this.shapes = null;
               this.strokes = null;
               this.outlines = null;
               this.labels = null;
               this.fallbackLabels.clear();
            }
         }
      }
   }

   public void drawFallbackLabels() {
      for (FallbackLabel label : this.fallbackLabels) {
         TextWidthCache.draw(label.font(), label.text(), label.x(), label.y(), label.color(), label.width(), 8.0F * this.scale);
      }

      this.fallbackLabels.clear();
   }
}
