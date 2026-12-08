package tech.templar.ui;
import tech.templar.config.SettingsStyleStore;
import tech.templar.render.Font;
import tech.templar.util.ui.Controller;
import tech.templar.util.render.Paint;
import tech.templar.util.render.Painter;
import tech.templar.util.text.TextWidthCache;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;
import tech.templar.base.mixins.SettingsSliderAccessor;
import tech.templar.base.mixins.SettingsTooltipAccessor;
import tech.templar.base.mixins.SettingsWidgetAccessor;

public final class PauseMenuCapture {
   public static final List<Paint> pending = new ArrayList<>();
   public static final Set<AbstractWidget> pauseLabels = Collections.newSetFromMap(new IdentityHashMap<>());
   public static String wrapText;
   public static Font wrapFont;
   public static float wrapWidth;
   public static List<String> wrapLines = List.of();

   public static boolean capture(AbstractWidget widget) {
      Controller controller = SettingsStyleStore.current();
      return controller != null && controller.manages(widget);
   }

   public static boolean captureBackground(AbstractWidget widget, GuiGraphicsExtractor graphics) {
      Controller controller = SettingsStyleStore.current();
      if (controller != null && !controller.customLayout() && RegisterNativeScreenUtil.decoratableBackground(widget)) {
         Matrix3x2fStack pose = graphics.pose();
         if (pose.m00() == 1.0F && pose.m11() == 1.0F && pose.m01() == 0.0F && pose.m10() == 0.0F && pose.m20() == 0.0F && pose.m21() == 0.0F) {
            pending.add(new Paint(widget, graphics.scissorStack.peek()));
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean capturePauseLabel(AbstractWidget widget) {
      Controller controller = SettingsStyleStore.current();
      if (controller != null && controller.screen() instanceof PauseScreen && RegisterNativeScreenUtil.standardControl(widget)) {
         if (pending.stream().noneMatch(paint -> paint.widget() == widget)) {
            return false;
         }

         pauseLabels.add(widget);
         return true;
      } else {
         return false;
      }
   }

   public static Component tooltip(AbstractWidget widget) {
      if (widget == null) {
         return null;
      }

      Tooltip tooltip = ((SettingsWidgetAccessor)widget).templar$tooltip().get();
      return tooltip == null ? null : ((SettingsTooltipAccessor)tooltip).templar$message();
   }

   public static List<String> wrap(String text, Font font, float width) {
      if (text.equals(wrapText) && font == wrapFont && width == wrapWidth) {
         return wrapLines;
      }

      List<String> lines = new ArrayList<>();

      for (String paragraph : text.split("\\n", -1)) {
         StringBuilder line = new StringBuilder();

         for (String word : paragraph.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && TextWidthCache.width(font, next) > width) {
               lines.add(line.toString());
               line.setLength(0);
            }

            if (!line.isEmpty()) {
               line.append(' ');
            }

            line.append(word);
         }

         lines.add(line.toString());
      }

      wrapText = text;
      wrapFont = font;
      wrapWidth = width;
      wrapLines = List.copyOf(lines);
      return wrapLines;
   }

   public static void render(net.minecraft.client.gui.screens.Screen screen) {
      if (!pending.isEmpty()) {
         try (Painter painter = new Painter(screen)) {
            try {
               for (Paint paint : pending) {
                  AbstractWidget widget = paint.widget();
                  if (widget.visible) {
                     if (paint.clip() != null) {
                        painter.clip(paint.clip());
                     }

                     try {
                        painter.rect(
                           widget.getX(),
                           widget.getY(),
                           widget.getWidth(),
                           widget.getHeight(),
                           2.0F,
                           !widget.isHovered() && !widget.isFocused() ? -1693445865 : -1339742669
                        );
                        if (widget.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
                           painter.outline(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight(), 2.0F, 0.5F, -11371526);
                        }

                        if (pauseLabels.contains(widget)) {
                           painter.centeredInBox(
                              widget.getMessage().getString(),
                              widget.getX() + widget.getWidth() / 2.0F,
                              widget.getY() + widget.getHeight() / 2.0F,
                              8.0F,
                              widget.isActive() ? -1184269 : -9145216
                           );
                        }

                        if (widget instanceof AbstractSliderButton slider) {
                           float x = widget.getX() + 4;
                           float width = widget.getWidth() - 8;
                           float fraction = (float)((SettingsSliderAccessor)slider).templar$value();
                           painter.rect(x, widget.getY() + widget.getHeight() - 4, width, 1.2F, 0.6F, -12303279);
                           painter.rect(x, widget.getY() + widget.getHeight() - 4, width * fraction, 1.2F, 0.6F, -11371526);
                           painter.rect(
                              x + width * fraction - 2.0F, widget.getY() + widget.getHeight() - 5.5F, 4.0F, 4.0F, 2.0F, widget.active ? -1184269 : -9145216
                           );
                        }
                     } finally {
                        if (paint.clip() != null) {
                           painter.unclip();
                        }
                     }
                  }
               }

               painter.finish();
            } finally {
               clear();
            }
         }
      }
   }

   public static void clear() {
      pending.clear();
      pauseLabels.clear();
   }
}
