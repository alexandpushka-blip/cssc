package tech.templar.base.setting;
import tech.templar.util.script.LuaSafe;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public class KeyBindManagerInstance {
   public KeyMapping key;

   @LuaSafe
   public boolean isKeyPressed(int keyCode) {
      if (keyCode != 0) {
         long windowHandle = Minecraft.getInstance().getWindow().handle();
         return GLFW.glfwGetKey(windowHandle, keyCode) == 1;
      } else {
         return false;
      }
   }
}
