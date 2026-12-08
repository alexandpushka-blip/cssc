package tech.templar.render;
import tech.templar.ui.ThemeManager;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class WorldBoxRenderer implements BlurAware {
   public static final float EDGE = 0.0075F;

   public static void render(AABB box) {
      Vec3 camera = mc.gameRenderer.mainCamera().position();
      float x0 = (float)(box.minX - camera.x);
      float x1 = (float)(box.maxX - camera.x);
      float y0 = (float)(box.minY - camera.y);
      float y1 = (float)(box.maxY - camera.y);
      float z0 = (float)(box.minZ - camera.z);
      float z1 = (float)(box.maxZ - camera.z);
      if (Float.isFinite(x0) && Float.isFinite(x1) && Float.isFinite(y0) && Float.isFinite(y1) && Float.isFinite(z0) && Float.isFinite(z1)) {
         int color = -436207616 | ThemeManager.primary() & 16777215;
         ShapeBatch.begin();

         for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
               float x = a == 0 ? x0 : x1;
               float y = a == 0 ? y0 : y1;
               float z = b == 0 ? z0 : z1;
               float by = b == 0 ? y0 : y1;
               cuboid(x0 - 0.0075F, y - 0.0075F, z - 0.0075F, x1 + 0.0075F, y + 0.0075F, z + 0.0075F, color);
               cuboid(x - 0.0075F, y0 - 0.0075F, z - 0.0075F, x + 0.0075F, y1 + 0.0075F, z + 0.0075F, color);
               cuboid(x - 0.0075F, by - 0.0075F, z0 - 0.0075F, x + 0.0075F, by + 0.0075F, z1 + 0.0075F, color);
            }
         }

         ShapeBatch.flush(true);
      }
   }

   public static void cuboid(float x0, float y0, float z0, float x1, float y1, float z1, int color) {
      quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, color);
      quad(x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, color);
      quad(x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, color);
      quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, color);
      quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, color);
      quad(x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, color);
   }

   public static void quad(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int color) {
      ShapeBatch.tri(ax, ay, az, bx, by, bz, cx, cy, cz, color);
      ShapeBatch.tri(ax, ay, az, cx, cy, cz, dx, dy, dz, color);
   }
}
