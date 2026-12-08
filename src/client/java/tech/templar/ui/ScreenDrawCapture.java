package tech.templar.ui;
import tech.templar.util.ui.Push;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

public final class ScreenDrawCapture {
   public static final Push CLOSING_OPACITY = new Push();
   public static List<Consumer<GuiRenderState>> drawing = List.of();
   public static net.minecraft.client.gui.screens.Screen capturedScreen;
   public static int width;
   public static int height;
   public static int guiScale;
   public static float capturedOpacity;
   public static boolean closing;

   public static void capture(
      net.minecraft.client.gui.screens.Screen screen, GuiGraphicsExtractor graphics, float opacity, List<Consumer<GuiRenderState>> commands
   ) {
      capturedScreen = screen;
      width = graphics.guiWidth();
      height = graphics.guiHeight();
      guiScale = Minecraft.getInstance().getWindow().getGuiScale();
      capturedOpacity = opacity;
      drawing = commands;
      closing = false;
   }

   public static void close(net.minecraft.client.gui.screens.Screen screen) {
      if (screen == capturedScreen && !drawing.isEmpty()) {
         capturedScreen = null;
         closing = true;
         long now = System.nanoTime();
         CLOSING_OPACITY.snap(capturedOpacity);
         long duration = Math.min(100000000L, 65L);
         CLOSING_OPACITY.moveTo(0.0F, now, Math.max(1L, (long)((float)duration * capturedOpacity)));
      } else {
         clear();
      }
   }

   public static void opened(net.minecraft.client.gui.screens.Screen screen) {
      if (screen != null || !closing) {
         clear();
      }
   }

   public static void extract(GuiGraphicsExtractor graphics) {
      Minecraft minecraft = Minecraft.getInstance();
      if (closing) {
         long now = System.nanoTime();
         if (minecraft.gui.screen() == null
            && minecraft.gui.overlay() == null
            && minecraft.level != null
            && minecraft.player != null
            && minecraft.player.isAlive()
            && width == graphics.guiWidth()
            && height == graphics.guiHeight()
            && guiScale == minecraft.getWindow().getGuiScale()
            && !CLOSING_OPACITY.settled(now)) {
            GuiRenderState state = graphics.guiRenderState;
            GuiTransitionState frame = GuiTransitionState.of(state);
            frame.begin(CLOSING_OPACITY.value(now), false);

            try {
               state.nextStratum();

               for (Consumer<GuiRenderState> command : drawing) {
                  command.accept(state);
               }
            } finally {
               frame.end();
            }
         } else {
            clear();
         }
      }
   }

   public static void clear() {
      drawing = List.of();
      capturedScreen = null;
      closing = false;
   }
}
