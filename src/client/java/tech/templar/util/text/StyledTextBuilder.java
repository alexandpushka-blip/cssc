package tech.templar.util.text;
import tech.templar.util.render.CreatePrefixUtil;
import tech.templar.util.world.Style;
import tech.templar.render.core.Color;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class StyledTextBuilder {
   public final List<Component> parts = new ArrayList<>();
   public net.minecraft.network.chat.Style currentStyle = net.minecraft.network.chat.Style.EMPTY;

   public static StyledTextBuilder create() {
      return new StyledTextBuilder();
   }

   public StyledTextBuilder text(String text) {
      Component component = Component.literal(text).setStyle(this.currentStyle);
      this.parts.add(component);
      return this;
   }

   public StyledTextBuilder bold() {
      this.currentStyle = this.currentStyle.withBold(true);
      return this;
   }

   public StyledTextBuilder italic() {
      this.currentStyle = this.currentStyle.withItalic(true);
      return this;
   }

   public StyledTextBuilder underline() {
      this.currentStyle = this.currentStyle.withUnderlined(true);
      return this;
   }

   public StyledTextBuilder strikethrough() {
      this.currentStyle = this.currentStyle.withStrikethrough(true);
      return this;
   }

   public StyledTextBuilder obfuscated() {
      this.currentStyle = this.currentStyle.withObfuscated(true);
      return this;
   }

   public StyledTextBuilder color(int rgb) {
      this.currentStyle = this.currentStyle.withColor(rgb);
      return this;
   }

   public StyledTextBuilder color(java.awt.Color color) {
      return this.color(color.getRGB());
   }

   public StyledTextBuilder color(ChatFormatting formatting) {
      this.currentStyle = this.currentStyle.withColor(formatting);
      return this;
   }

   public StyledTextBuilder reset() {
      this.currentStyle = net.minecraft.network.chat.Style.EMPTY;
      return this;
   }

   public StyledTextBuilder gradient(String text, java.awt.Color[] colors) {
      if (colors.length == 0) {
         return this.text(text);
      }

      if (colors.length == 1) {
         return this.color(colors[0]).text(text).reset();
      }

      char[] chars = text.toCharArray();

      for (int i = 0; i < chars.length; i++) {
         float ratio = chars.length > 1 ? (float)i / (chars.length - 1) : 0.0F;
         java.awt.Color interpolatedColor = this.interpolateColor(colors, ratio);
         Component charComponent = Component.literal(String.valueOf(chars[i])).setStyle(this.currentStyle.withColor(interpolatedColor.getRGB()));
         this.parts.add(charComponent);
      }

      return this;
   }

   public java.awt.Color interpolateColor(java.awt.Color[] colors, float ratio) {
      if (colors.length == 1) {
         return colors[0];
      }

      float scaledRatio = ratio * (colors.length - 1);
      int lowerIndex = (int)Math.floor(scaledRatio);
      int upperIndex = Math.min(lowerIndex + 1, colors.length - 1);
      if (lowerIndex == upperIndex) {
         return colors[lowerIndex];
      }

      float localRatio = scaledRatio - lowerIndex;
      java.awt.Color lower = colors[lowerIndex];
      java.awt.Color upper = colors[upperIndex];
      int red = (int)(lower.getRed() + localRatio * (upper.getRed() - lower.getRed()));
      int green = (int)(lower.getGreen() + localRatio * (upper.getGreen() - lower.getGreen()));
      int blue = (int)(lower.getBlue() + localRatio * (upper.getBlue() - lower.getBlue()));
      return new java.awt.Color(red, green, blue);
   }

   public Component build() {
      MutableComponent result = Component.empty();

      for (Component part : this.parts) {
         result.append(part);
      }

      return result;
   }

   public void send() {
      CreatePrefixUtil.send(this.build());
   }
}
