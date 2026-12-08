package tech.templar.util.system;
import tech.templar.util.script.LuaSafe;
import tech.templar.render.Camera;

import net.minecraft.client.Minecraft;

public class CInstance {
   @LuaSafe
   public void setCamPos(double x, double y, double z) {
      if (Minecraft.getInstance().gameRenderer.mainCamera() instanceof Camera camera) {
         camera.hmi$setPosValues((float)x, (float)y, (float)z);
      }
   }

   @LuaSafe
   public void setCamRot(double x, double y, double z) {
      if (Minecraft.getInstance().gameRenderer.mainCamera() instanceof Camera camera) {
         camera.hmi$setRotationValues((float)x, (float)y, (float)z);
      }
   }
}
