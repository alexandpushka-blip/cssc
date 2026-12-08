package tech.templar.util.render;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class IsKeyDownUtil {
   public static final int PRESS = 1;
   public static final int RELEASE = 0;
   public static final int REPEAT = 2;

   public static boolean isKeyDown(int key) {
      return key >= 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
   }

   public static boolean isMouseButtonDown(int button) {
      return button >= 0 && button <= 7 && GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().handle(), button) == 1;
   }
}
