package tech.templar.util.system;
import tech.templar.util.text.FormattedText;
import tech.templar.util.world.Style;

import java.util.Arrays;
import java.util.Optional;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.util.StringDecomposer;

public final class Probe implements FormattedCharSink, FormattedCharSequence {
   public int[] indices = new int[32];
   public int[] codepoints = new int[32];
   public net.minecraft.network.chat.Style[] styles = new net.minecraft.network.chat.Style[32];
   public int length;
   public int hash;
   public boolean obfuscated;
   public net.minecraft.network.chat.Style lastStyle;
   public int lastStyleHash;

   public void capture(FormattedCharSequence text) {
      text.accept(this);
   }

   public void capture(net.minecraft.network.chat.FormattedText text) {
      text.visit((style, part) -> {
         StringDecomposer.iterateFormatted(part, style, this);
         return Optional.empty();
      }, net.minecraft.network.chat.Style.EMPTY);
   }

   public boolean accept(int index, net.minecraft.network.chat.Style style, int codepoint) {
      if (this.length == this.styles.length) {
         int capacity = Math.multiplyExact(this.length, 2);
         this.indices = Arrays.copyOf(this.indices, capacity);
         this.codepoints = Arrays.copyOf(this.codepoints, capacity);
         this.styles = Arrays.copyOf(this.styles, capacity);
      }

      this.indices[this.length] = index;
      this.codepoints[this.length] = codepoint;
      this.styles[this.length++] = style;
      this.obfuscated = this.obfuscated | style.isObfuscated();
      if (style != this.lastStyle) {
         this.lastStyle = style;
         this.lastStyleHash = renderingHash(style);
      }

      this.hash = 31 * (31 * (31 * this.hash + index) + codepoint) + this.lastStyleHash;
      return true;
   }

   public static int renderingHash(net.minecraft.network.chat.Style style) {
      int value = style.getFont().hashCode();
      value = 31 * value + (style.getColor() == null ? 0 : style.getColor().getValue());
      value = 31 * value + (style.getShadowColor() == null ? 0 : style.getShadowColor());
      value = 31 * value + (style.isBold() ? 1 : 0);
      value = 31 * value + (style.isItalic() ? 1 : 0);
      value = 31 * value + (style.isUnderlined() ? 1 : 0);
      return 31 * value + (style.isStrikethrough() ? 1 : 0);
   }

   public boolean accept(FormattedCharSink sink) {
      for (int i = 0; i < this.length; i++) {
         if (!sink.accept(this.indices[i], this.styles[i], this.codepoints[i])) {
            return false;
         }
      }

      return true;
   }

   public void clear() {
      Arrays.fill(this.styles, 0, this.length, null);
      if (this.styles.length > 1024) {
         this.indices = new int[32];
         this.codepoints = new int[32];
         this.styles = new net.minecraft.network.chat.Style[32];
      }

      this.length = this.hash = 0;
      this.obfuscated = false;
      this.lastStyle = null;
   }
}
