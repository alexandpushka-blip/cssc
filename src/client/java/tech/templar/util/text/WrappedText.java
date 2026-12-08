package tech.templar.util.text;
import tech.templar.util.system.Probe;
import tech.templar.util.world.Style;

import java.util.Arrays;
import java.util.Optional;
import net.minecraft.network.chat.FormattedText.ContentConsumer;
import net.minecraft.network.chat.FormattedText.StyledContentConsumer;

public final class WrappedText implements net.minecraft.network.chat.FormattedText, StyledContentConsumer<Object> {
   public String[] parts;
   public net.minecraft.network.chat.Style[] styles;
   public int length;
   public int hash;
   public long characters;

   public WrappedText() {
      this.parts = new String[16];
      this.styles = new net.minecraft.network.chat.Style[16];
   }

   public WrappedText(WrappedText source) {
      this.parts = Arrays.copyOf(source.parts, source.length);
      this.styles = Arrays.copyOf(source.styles, source.length);
      this.length = source.length;
      this.hash = source.hash;
      this.characters = source.characters;
   }

   public void capture(net.minecraft.network.chat.FormattedText text) {
      text.visit(this, net.minecraft.network.chat.Style.EMPTY);
   }

   public boolean cacheable() {
      return this.length <= 64 && this.characters <= 1024L;
   }

   public WrappedText freeze() {
      return new WrappedText(this);
   }

   public Optional<Object> accept(net.minecraft.network.chat.Style style, String part) {
      if (this.length == this.parts.length) {
         this.parts = Arrays.copyOf(this.parts, Math.max(16, this.length * 2));
         this.styles = Arrays.copyOf(this.styles, this.parts.length);
      }

      this.parts[this.length] = part;
      this.styles[this.length++] = style;
      this.characters = this.characters + part.length();
      this.hash = 31 * (31 * this.hash + part.hashCode()) + Probe.renderingHash(style);
      return Optional.empty();
   }

   public <T> Optional<T> visit(ContentConsumer<T> consumer) {
      for (int i = 0; i < this.length; i++) {
         Optional<T> result = consumer.accept(this.parts[i]);
         if (result.isPresent()) {
            return result;
         }
      }

      return Optional.empty();
   }

   public <T> Optional<T> visit(StyledContentConsumer<T> consumer, net.minecraft.network.chat.Style base) {
      for (int i = 0; i < this.length; i++) {
         Optional<T> result = consumer.accept(base == net.minecraft.network.chat.Style.EMPTY ? this.styles[i] : this.styles[i].applyTo(base), this.parts[i]);
         if (result.isPresent()) {
            return result;
         }
      }

      return Optional.empty();
   }

   public void clear() {
      Arrays.fill(this.parts, 0, this.length, null);
      Arrays.fill(this.styles, 0, this.length, null);
      if (this.parts.length > 64) {
         this.parts = new String[16];
         this.styles = new net.minecraft.network.chat.Style[16];
      }

      this.length = this.hash = 0;
      this.characters = 0L;
   }

   @Override
   public int hashCode() {
      return this.hash;
   }

   @Override
   public boolean equals(Object other) {
      if (other == this) {
         return true;
      }

      if (other instanceof WrappedText value && this.hash == value.hash && this.length == value.length) {
         for (int i = 0; i < this.length; i++) {
            if (!this.parts[i].equals(value.parts[i]) || !this.styles[i].equals(value.styles[i])) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }
}
