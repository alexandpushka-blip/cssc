package tech.templar.util.render;
import tech.templar.util.player.CurrentServer;
import tech.templar.util.text.StyledTextBuilder;
import tech.templar.util.world.Style;
import tech.templar.render.core.Color;
import tech.templar.render.BlurAware;

import java.util.Optional;
import lombok.Generated;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class CreatePrefixUtil implements BlurAware {
   public static final java.awt.Color ARROW_COLOR = new java.awt.Color(120, 120, 120);

   public static Component createPrefix(int primary, int secondary) {
      java.awt.Color accent = new java.awt.Color(primary);
      java.awt.Color base = new java.awt.Color(secondary);
      java.awt.Color start = new java.awt.Color(
         Math.round(base.getRed() * 0.25F + accent.getRed() * 0.75F),
         Math.round(base.getGreen() * 0.25F + accent.getGreen() * 0.75F),
         Math.round(base.getBlue() * 0.25F + accent.getBlue() * 0.75F)
      );
      java.awt.Color end = new java.awt.Color(
         Math.round(accent.getRed() + (255 - accent.getRed()) * 0.35F),
         Math.round(accent.getGreen() + (255 - accent.getGreen()) * 0.35F),
         Math.round(accent.getBlue() + (255 - accent.getBlue()) * 0.35F)
      );
      return StyledTextBuilder.create().bold().gradient("Templar", new java.awt.Color[]{start, accent, end}).color(ARROW_COLOR).text(" → ").reset().build();
   }

   public static void send(Object message) {
      if (message != null) {
         if (!mc.isSameThread()) {
            mc.execute(() -> send(message));
         } else if (mc.player != null) {
            Component text = CurrentServer.current().copy().append(Component.literal(String.valueOf(message)));
            mc.player.sendSystemMessage(text);
         }
      }
   }

   public static void send(Component message) {
      if (message != null) {
         if (!mc.isSameThread()) {
            mc.execute(() -> send(message));
         } else if (mc.player != null) {
            MutableComponent translated = Component.empty();
            message.visit((style, segment) -> {
               translated.append(Component.literal(segment).setStyle(style));
               return Optional.empty();
            }, net.minecraft.network.chat.Style.EMPTY);
            Component text = CurrentServer.current().copy().append(translated);
            mc.player.sendSystemMessage(text);
         }
      }
   }

   public static void send(Object... messages) {
      if (messages != null) {
         StringBuilder sb = new StringBuilder();

         for (int i = 0; i < messages.length; i++) {
            sb.append(messages[i]);
            if (i < messages.length - 1) {
               sb.append(" ");
            }
         }

         send(sb.toString());
      }
   }

   @Generated
   public CreatePrefixUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
