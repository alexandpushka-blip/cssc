package tech.templar.util.text;
import tech.templar.render.core.Color;
import tech.templar.render.Batch;
import tech.templar.render.Drawable;
import tech.templar.render.Font;
import tech.templar.render.RectColors;
import tech.templar.ui.PickerTitle;

import com.ferra13671.gltextureutils.GLTexture;
import com.ferra13671.gltextureutils.Pair;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

public class Texts implements Drawable {
   public final Map<GLTexture, Batch> batches = new HashMap<>();
   public final Font font;
   public final Runnable preDrawRunnable;
   public boolean built = false;

   public Texts() {
      this((Font)null);
   }

   public Texts(Font font) {
      this(font, null);
   }

   public Texts(Runnable preDrawRunnable) {
      this(null, preDrawRunnable);
   }

   public Texts(Font font, Runnable preDrawRunnable) {
      this.font = font;
      this.preDrawRunnable = preDrawRunnable;
   }

   public Texts text(String text, float x, float y) {
      return this.text(new PickerTitle(text, x, y));
   }

   public Texts text(String text, float x, float y, Color color) {
      if (this.font != null && text.indexOf(167) < 0) {
         Color resolved = color.multiplyWhite();
         float startX = x;

         for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            Glyph glyph = this.font.getGlyph(character);
            if (character == '\n') {
               x = startX;
               y += glyph.height();
            }

            x = Math.round(x);
            y = Math.round(y);
            GLTexture texture = glyph.instance().getTexture();
            Batch batch = this.batches.get(texture);
            if (batch == null) {
               batch = new Batch().setTexture(texture);
               this.batches.put(texture, batch);
            }

            batch.rectSizedColor(x, y, glyph.width(), glyph.height(), resolved, glyph.border(), null);
            x += glyph.width();
         }

         return this;
      } else {
         return this.text(new PickerTitle(text, x, y).withColor(color));
      }
   }

   public Texts text(Component component, float x, float y) {
      return this.text(new PickerTitle(component, x, y));
   }

   public Texts text(char character, float x, float y, Color color) {
      if (character == 167) {
         return this;
      }

      Glyph glyph = this.font.getGlyph(character);
      this.appendGlyph(glyph, Math.round(x), Math.round(character == '\n' ? y + glyph.height() : y), color.multiplyWhite());
      return this;
   }

   public Texts tabularText(String value, float x, float y, float scale, Color color) {
      float digitWidth = this.font.getDigitWidth() / scale;
      Color resolved = color.multiplyWhite();

      for (int i = 0; i < value.length(); i++) {
         char character = value.charAt(i);
         Glyph glyph = this.font.getGlyph(character);
         float width = character != '\n' && character != 167 ? glyph.width() / scale : 0.0F;
         float advance = character >= '0' && character <= '9' ? digitWidth : width;
         if (character != 167) {
            this.appendGlyph(
               glyph, Math.round((x + (advance - width) * 0.5F) * scale), Math.round(y * scale + (character == '\n' ? glyph.height() : 0.0F)), resolved
            );
         }

         x += advance;
      }

      return this;
   }

   public void appendGlyph(Glyph glyph, float x, float y, Color color) {
      GLTexture texture = glyph.instance().getTexture();
      Batch batch = this.batches.get(texture);
      if (batch == null) {
         batch = new Batch().setTexture(texture);
         this.batches.put(texture, batch);
      }

      batch.rectSizedColor(x, y, glyph.width(), glyph.height(), color, glyph.border(), null);
   }

   public Texts text(FormattedText text, float x, float y) {
      return this.text(new PickerTitle(text, x, y));
   }

   public Texts text(PickerTitle text) {
      float x = text.getX();
      float y = text.getY();
      boolean rightFading = text.hasRightFade();
      boolean gradient = text.hasHorizontalGradient();

      for (Pair<Supplier<Color>, char[]> component : text.getText().getComponents()) {
         Color componentColor = (Color)((Supplier)component.getLeft()).get();
         Color color = text.getColor().multiply(componentColor);
         Color endColor = gradient ? text.getGradientEndColor().multiply(componentColor) : color;
         Color shadowColor = null;

         for (char _char : (char[])component.getRight()) {
            Glyph glyph = text.getFont() != null ? text.getFont().getGlyph(_char) : this.font.getGlyph(_char);
            if (_char == '\n') {
               x = text.getX();
               y += glyph.height();
            }

            if (text.getTransform() == null) {
               x = Math.round(x);
               y = Math.round(y);
            }

            GLTexture texture = glyph.instance().getTexture();
            Batch batch = this.batches.get(texture);
            if (batch == null) {
               batch = new Batch().setTexture(texture);
               this.batches.put(texture, batch);
            }

            if (text.isShadow()) {
               if (shadowColor == null) {
                  shadowColor = Color.of(0, 0, 0, 255);
               }

               if (rightFading) {
                  batch.rectSized(
                     x + 1.0F,
                     y + 1.0F,
                     glyph.width(),
                     glyph.height(),
                     RectColors.horizontalGradient(
                        multiplyAlpha(shadowColor, rightFadeAt(text, x + 1.0F)), multiplyAlpha(shadowColor, rightFadeAt(text, x + 1.0F + glyph.width()))
                     ),
                     glyph.border(),
                     text.getTransform()
                  );
               } else {
                  batch.rectSizedColor(x + 1.0F, y + 1.0F, glyph.width(), glyph.height(), shadowColor, glyph.border(), text.getTransform());
               }
            }

            if (!rightFading && !gradient) {
               batch.rectSizedColor(x, y, glyph.width(), glyph.height(), color, glyph.border(), text.getTransform());
            } else {
               batch.rectSized(
                  x,
                  y,
                  glyph.width(),
                  glyph.height(),
                  RectColors.horizontalGradient(
                     multiplyAlpha(gradientColor(text, color, endColor, x), rightFadeAt(text, x)),
                     multiplyAlpha(gradientColor(text, color, endColor, x + glyph.width()), rightFadeAt(text, x + glyph.width()))
                  ),
                  glyph.border(),
                  text.getTransform()
               );
            }

            x += glyph.width();
         }
      }

      return this;
   }

   public static float rightFadeAt(PickerTitle text, float x) {
      if (!text.hasRightFade() || x <= text.getRightFadeStart()) {
         return 1.0F;
      } else {
         return x >= text.getRightFadeEnd() ? 0.0F : 1.0F - (x - text.getRightFadeStart()) / (text.getRightFadeEnd() - text.getRightFadeStart());
      }
   }

   public static Color gradientColor(PickerTitle text, Color left, Color right, float x) {
      if (!text.hasHorizontalGradient()) {
         return left;
      }

      float t = Math.clamp((x - text.getGradientStartX()) / (text.getGradientEndX() - text.getGradientStartX()), 0.0F, 1.0F);
      float[] a = left.getColor();
      float[] b = right.getColor();
      return Color.of(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t, a[3] + (b[3] - a[3]) * t);
   }

   public static Color multiplyAlpha(Color color, float multiplier) {
      if (multiplier == 1.0F) {
         return color;
      }

      float[] rgba = color.getColor();
      return Color.of(rgba[0], rgba[1], rgba[2], rgba[3] * Math.clamp(multiplier, 0.0F, 1.0F));
   }

   @Override
   public boolean isBuilt() {
      return this.built;
   }

   public Texts build() {
      try {
         this.batches.forEach((texture, batch) -> batch.build());
         this.built = true;
         return this;
      } catch (RuntimeException | Error failure) {
         this.closeAfterFailure(failure);
         throw failure;
      }
   }

   public Texts tryDraw() {
      try {
         if (this.preDrawRunnable != null) {
            this.preDrawRunnable.run();
         }

         this.batches.forEach((texture, batch) -> batch.tryDraw());
         return this;
      } catch (RuntimeException | Error failure) {
         this.closeAfterFailure(failure);
         throw failure;
      }
   }

   public void closeAfterFailure(Throwable failure) {
      try {
         this.close();
      } catch (RuntimeException | Error cleanupFailure) {
         failure.addSuppressed(cleanupFailure);
      }
   }

   @Override
   public void close() {
      this.batches.forEach((texture, batch) -> batch.close());
   }

   public Font getFontOrNull() {
      return this.font;
   }
}
