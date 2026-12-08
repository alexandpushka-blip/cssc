package tech.templar.util.text;
import tech.templar.util.world.Style;
import tech.templar.render.core.Color;
import tech.templar.render.RenderBootstrap;

import com.ferra13671.gltextureutils.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.Generated;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

public class FormattedText {
   public final List<Pair<Supplier<Color>, char[]>> components = new ArrayList<>();

   public FormattedText(String s) {
      this.appendLegacy(Color.ofRGBA(-1), s);
   }

   public FormattedText(Component component) {
      this.append(component);
   }

   public FormattedText(net.minecraft.network.chat.FormattedText text) {
      this.append(text);
   }

   public FormattedText appendLegacy(Color initialColor, String s) {
      if (s.indexOf(167) < 0) {
         if (!s.isEmpty()) {
            this.components.add(new Pair((Supplier<Color>)() -> initialColor, s.toCharArray()));
         }

         return this;
      } else {
         Color currentColor = initialColor;
         boolean listenFormat = false;
         StringBuilder characters = new StringBuilder(s.length());

         for (int i = 0; i < s.length(); i++) {
            char _char = s.charAt(i);
            if (_char == 167) {
               listenFormat = true;
            } else if (listenFormat) {
               Color c = RenderBootstrap.getColorFromMinecraftCode(_char);
               if (c != null) {
                  this.appendComponent(currentColor, characters);
                  currentColor = c;
               }

               listenFormat = false;
            } else {
               characters.append(_char);
            }
         }

         this.appendComponent(currentColor, characters);
         return this;
      }
   }

   public void appendComponent(Color color, StringBuilder characters) {
      if (!characters.isEmpty()) {
         char[] run = new char[characters.length()];
         characters.getChars(0, characters.length(), run, 0);
         Color currentColor = color;
         this.components.add(new Pair((Supplier<Color>)() -> currentColor, run));
         characters.setLength(0);
      }
   }

   public FormattedText append(String text) {
      return this.append(new FormattedText(text));
   }

   public FormattedText append(Component component) {
      return component == null ? this : this.append((net.minecraft.network.chat.FormattedText)component);
   }

   public FormattedText append(net.minecraft.network.chat.FormattedText text) {
      if (text == null) {
         return this;
      }

      text.visit((style, content) -> {
         this.appendLegacy(colorFromStyle(style), content);
         return Optional.empty();
      }, net.minecraft.network.chat.Style.EMPTY);
      return this;
   }

   public FormattedText append(FormattedText formattedText) {
      this.components.addAll(formattedText.getComponents());
      return this;
   }

   public FormattedText append(Supplier<Color> color, String text) {
      this.components.add(new Pair(color, text.toCharArray()));
      return this;
   }

   public static Color colorFromStyle(net.minecraft.network.chat.Style style) {
      TextColor color = style.getColor();
      return color != null ? Color.ofRGB(color.getValue()) : Color.ofRGBA(-1);
   }

   @Generated
   public List<Pair<Supplier<Color>, char[]>> getComponents() {
      return this.components;
   }
}
