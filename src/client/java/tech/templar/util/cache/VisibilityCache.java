package tech.templar.util.cache;
import tech.templar.world.Entity;
import tech.templar.world.PlayerVisibility;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public final class VisibilityCache {
   public static final int[] BUDGET = new int[]{4, 6, 8};
   public static final int[] HIDDEN_TTL_MS = new int[]{150, 120, 90};
   public static final int[] VISIBLE_TTL_MS = new int[]{450, 350, 250};
   public static final int MAX_STEPS = 160;
   public static final Int2ObjectOpenHashMap<PlayerVisibility> CACHE = new Int2ObjectOpenHashMap();
   public static final MutableBlockPos POS = new MutableBlockPos();
   public static ClientLevel lastLevel;
   public static int checksThisFrame;
   public static long lastSweep;

   public static void clear() {
      CACHE.clear();
      lastLevel = null;
      checksThisFrame = 0;
   }

   public static void beginFrame() {
      checksThisFrame = 0;
      ClientLevel level = Minecraft.getInstance().level;
      if (level != lastLevel) {
         CACHE.clear();
         lastLevel = level;
      }

      long now = System.currentTimeMillis();
      if (now - lastSweep > 5000L) {
         CACHE.values().removeIf(entry -> now - entry.lastSeen > 5000L);
         lastSweep = now;
      }
   }

   public static boolean isVisible(net.minecraft.world.entity.Entity entity, double camX, double camY, double camZ, int tier) {
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc.level;
      if (level != null && entity != mc.player && !(entity instanceof Player) && !mc.shouldEntityAppearGlowing(entity)) {
         double dx = entity.getX() - camX;
         double dy = entity.getY() - camY;
         double dz = entity.getZ() - camZ;
         if (dx * dx + dy * dy + dz * dz < 64.0) {
            return true;
         }

         AABB box = entity.getBoundingBox();
         if (!(box.getXsize() > 6.0) && !(box.getYsize() > 6.0) && !(box.getZsize() > 6.0)) {
            long now = System.currentTimeMillis();
            PlayerVisibility entry = (PlayerVisibility)CACHE.get(entity.getId());
            if (entry != null && !entity.getUUID().equals(entry.uuid)) {
               CACHE.remove(entity.getId());
               entry = null;
            }

            if (entry != null && now < entry.nextCheck) {
               double cameraShiftSq = distanceSq(camX, camY, camZ, entry.camX, entry.camY, entry.camZ);
               double entityShiftSq = distanceSq(entity.getX(), entity.getY(), entity.getZ(), entry.entityX, entry.entityY, entry.entityZ);
               if (cameraShiftSq < 2.25 && entityShiftSq < 1.0) {
                  entry.lastSeen = now;
                  return entry.visible;
               }
            }

            if (checksThisFrame >= BUDGET[tier]) {
               return true;
            }

            checksThisFrame++;
            boolean visible = hasClearRay(level, camX, camY, camZ, (box.minX + box.maxX) * 0.5, (box.minY + box.maxY) * 0.5, (box.minZ + box.maxZ) * 0.5);
            if (!visible) {
               double x = (box.minX + box.maxX) * 0.5;
               double y = (box.minY + box.maxY) * 0.5;
               double z = (box.minZ + box.maxZ) * 0.5;
               visible = hasClearRay(level, camX, camY, camZ, x, box.maxY, z)
                  || hasClearRay(level, camX, camY, camZ, x, box.minY, z)
                  || hasClearRay(level, camX, camY, camZ, box.minX, y, box.minZ)
                  || hasClearRay(level, camX, camY, camZ, box.minX, y, box.maxZ)
                  || hasClearRay(level, camX, camY, camZ, box.maxX, y, box.minZ)
                  || hasClearRay(level, camX, camY, camZ, box.maxX, y, box.maxZ);
            }

            if (entry == null) {
               entry = new PlayerVisibility();
               CACHE.put(entity.getId(), entry);
            }

            entry.uuid = entity.getUUID();
            entry.visible = visible;
            entry.camX = camX;
            entry.camY = camY;
            entry.camZ = camZ;
            entry.entityX = entity.getX();
            entry.entityY = entity.getY();
            entry.entityZ = entity.getZ();
            entry.lastSeen = now;
            entry.nextCheck = now + (visible ? VISIBLE_TTL_MS[tier] : HIDDEN_TTL_MS[tier]);
            return visible;
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public static double distanceSq(double ax, double ay, double az, double bx, double by, double bz) {
      double dx = ax - bx;
      double dy = ay - by;
      double dz = az - bz;
      return dx * dx + dy * dy + dz * dz;
   }

   public static boolean hasClearRay(ClientLevel level, double x0, double y0, double z0, double x1, double y1, double z1) {
      double dx = x1 - x0;
      double dy = y1 - y0;
      double dz = z1 - z0;
      int x = (int)Math.floor(x0);
      int y = (int)Math.floor(y0);
      int z = (int)Math.floor(z0);
      int endX = (int)Math.floor(x1);
      int endY = (int)Math.floor(y1);
      int endZ = (int)Math.floor(z1);
      if (x == endX && y == endY && z == endZ) {
         return true;
      }

      int sx = Double.compare(dx, 0.0);
      int sy = Double.compare(dy, 0.0);
      int sz = Double.compare(dz, 0.0);
      double stepX = sx == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dx);
      double stepY = sy == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dy);
      double stepZ = sz == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dz);
      double nextX = sx > 0 ? (x + 1 - x0) * stepX : (sx < 0 ? (x0 - x) * stepX : Double.POSITIVE_INFINITY);
      double nextY = sy > 0 ? (y + 1 - y0) * stepY : (sy < 0 ? (y0 - y) * stepY : Double.POSITIVE_INFINITY);
      double nextZ = sz > 0 ? (z + 1 - z0) * stepZ : (sz < 0 ? (z0 - z) * stepZ : Double.POSITIVE_INFINITY);

      for (int i = 0; i < 160; i++) {
         double next = Math.min(nextX, Math.min(nextY, nextZ));
         if (next >= 1.0) {
            return true;
         }

         if (nextX <= next) {
            x += sx;
            nextX += stepX;
         }

         if (nextY <= next) {
            y += sy;
            nextY += stepY;
         }

         if (nextZ <= next) {
            z += sz;
            nextZ += stepZ;
         }

         if (x == endX && y == endY && z == endZ) {
            return true;
         }

         POS.set(x, y, z);
         if (!level.hasChunkAt(POS)) {
            return true;
         }

         if (level.getBlockState(POS).isSolidRender()) {
            return false;
         }
      }

      return true;
   }
}
