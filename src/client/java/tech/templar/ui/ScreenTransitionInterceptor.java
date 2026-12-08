package tech.templar.ui;
import tech.templar.util.ui.Push;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

public final class ScreenTransitionInterceptor {
   public static final Push VISIBILITY = new Push();
   public static net.minecraft.client.gui.screens.Screen animatedScreen;
   public static boolean closing;
   public static boolean bypass;

   public static boolean intercept(net.minecraft.client.gui.screens.Screen current, net.minecraft.client.gui.screens.Screen requested) {
      if (!bypass && current != null && current != requested && supports(current)) {
         Minecraft minecraft = Minecraft.getInstance();
         if (!(current instanceof AbstractContainerScreen)) {
            if (requested != null || minecraft.player == null || minecraft.level == null || !minecraft.player.isAlive()) {
               return false;
            }

            if (current != animatedScreen) {
               return false;
            }

            if (closing) {
               return true;
            }

            long now = System.nanoTime();
            float visible = VISIBILITY.value(now);
            VISIBILITY.moveTo(0.0F, now, Math.max(1L, (long)((float)duration(current, true) * visible)));
            closing = true;
            return true;
         } else {
            if (requested == null && minecraft.player != null && minecraft.level != null && minecraft.player.isAlive()) {
               ScreenDrawCapture.close(current);
            } else {
               ScreenDrawCapture.clear();
            }

            return false;
         }
      } else {
         return false;
      }
   }

   public static void opened(net.minecraft.client.gui.screens.Screen screen) {
      if (!bypass) {
         ScreenDrawCapture.opened(screen);
         closing = false;
         animatedScreen = supports(screen) ? screen : null;
         if (animatedScreen != null) {
            VISIBILITY.snap(0.0F);
            VISIBILITY.moveTo(1.0F, System.nanoTime(), duration(screen, false));
         }
      }
   }

   public static void tick() {
      if (closing) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.gui.screen() != animatedScreen) {
            animatedScreen = null;
            closing = false;
         } else if (!supports(animatedScreen) || VISIBILITY.settled(System.nanoTime())) {
            finishClosing();
         }
      }
   }

   public static float progress(net.minecraft.client.gui.screens.Screen screen) {
      return screen != null && screen == animatedScreen && supports(screen) ? VISIBILITY.value(System.nanoTime()) : 1.0F;
   }

   public static boolean isClosing(net.minecraft.client.gui.screens.Screen screen) {
      return closing && screen != null && screen == animatedScreen;
   }

   public static boolean supports(net.minecraft.client.gui.screens.Screen screen) {
      return false;
   }

   public static void cancel() {
      ScreenDrawCapture.clear();
      if (closing) {
         finishClosing();
      } else {
         animatedScreen = null;
      }

      VISIBILITY.snap(1.0F);
   }

   public static void finishClosing() {
      closing = false;
      animatedScreen = null;
      bypass = true;

      try {
         Minecraft.getInstance().gui.setScreen(null);
      } finally {
         bypass = false;
      }
   }

   public static long duration(net.minecraft.client.gui.screens.Screen screen, boolean closing) {
      return screen instanceof ChatScreen ? (closing ? 110 : 180) : 120L;
   }
}
