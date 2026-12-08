package tech.templar.util.render;
import tech.templar.util.system.RefreshScheduler;
import tech.templar.render.FontGenerationUtil;
import tech.templar.ui.Window;

import com.mojang.blaze3d.platform.Monitor;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

public final class AnimationSlotBudget {
   public static final RefreshScheduler BUDGET = new RefreshScheduler();
   public static int depth;
   public static boolean limited;
   public static boolean refresh = true;
   public static com.mojang.blaze3d.platform.Window lastWindow;
   public static int x;
   public static int y;
   public static int width;
   public static int height;
   public static int rate;
   public static boolean fullscreen;
   public static long nextMonitorCheck;

   public static void begin() {
      if (depth > 0) {
         depth++;
      } else {
         long now = System.nanoTime();
         boolean enabled = false;
         int hz = enabled ? monitorRate(now) : 0;
         limited = enabled && hz > 0 && hz <= 1000;
         refresh = BUDGET.advance(now, hz, limited);
         depth = 1;
      }
   }

   public static void end() {
      if (depth <= 0) {
         throw new IllegalStateException("Unbalanced GUI animation scope");
      }

      if (--depth == 0) {
         limited = false;
         refresh = true;
      }
   }

   public static boolean retainsAnimatedSlots() {
      return depth > 0 && limited;
   }

   public static boolean shouldRefresh() {
      return refresh;
   }

   public static int monitorRate(long now) {
      com.mojang.blaze3d.platform.Window window = Minecraft.getInstance().getWindow();
      int nx = window.getX();
      int ny = window.getY();
      int nw = window.getWidth();
      int nh = window.getHeight();
      boolean nf = window.isFullscreen();
      if (window != lastWindow || nx != x || ny != y || nw != width || nh != height || nf != fullscreen || now - nextMonitorCheck >= 0L) {
         Monitor monitor = window.findBestMonitor();
         GLFWVidMode mode = monitor == null ? null : GLFW.glfwGetVideoMode(monitor.monitor());
         rate = mode == null ? 0 : mode.refreshRate();
         lastWindow = window;
         x = nx;
         y = ny;
         width = nw;
         height = nh;
         fullscreen = nf;
         nextMonitorCheck = now + 1000000000L;
      }

      return rate;
   }
}
