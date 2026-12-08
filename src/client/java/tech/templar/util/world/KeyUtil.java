package tech.templar.util.world;
import tech.templar.util.render.Fade;
import tech.templar.util.render.Transition;
import tech.templar.util.ui.Entry;

import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.nio.ByteBuffer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class KeyUtil {
   public static final int ROWS = 1024;
   public static final int CAPACITY = 2044;
   public static final int BYTES = 16384;

   public static int key(int x, int y, int z) {
      return x + 512 & 1023 | (y + 512 & 1023) << 10 | (z + 512 & 1023) << 20;
   }

   public static int hash(int key) {
      int value = key;
      value ^= value >>> 16;
      value *= 2146121005;
      value ^= value >>> 15;
      value *= -2073254261;
      value ^= value >>> 16;
      return Integer.remainderUnsigned(value, 2044);
   }

   public static void fill(ByteBuffer data, Fade fade, Vec3 camera, long now) {
      for (int i = 0; i < 16384; i += 4) {
         data.putInt(i, 0);
      }

      int ox = (int)Math.floor(camera.x);
      int oy = (int)Math.floor(camera.y);
      int oz = (int)Math.floor(camera.z);
      data.putFloat(0, (float)(camera.x - ox));
      data.putFloat(4, (float)(camera.y - oy));
      data.putFloat(8, (float)(camera.z - oz));
      data.putInt(16, ox);
      data.putInt(20, oy);
      data.putInt(24, oz);
      int inserted = 0;
      float total = 0.0F;
      int count = 0;
      ObjectIterator objectIterator = fade.transitions().long2ObjectEntrySet().iterator();

      while (objectIterator.hasNext()) {
         it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry<Transition> entry = (it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry<Transition>)objectIterator.next();
         long pos = entry.getLongKey();
         int x = BlockPos.getX(pos) - ox;
         int y = BlockPos.getY(pos) - oy;
         int z = BlockPos.getZ(pos) - oz;
         if (x >= -512 && x <= 511 && y >= -512 && y <= 511 && z >= -512 && z <= 511) {
            float opacity = ((Transition)entry.getValue()).value(now);
            total += opacity;
            count++;
            if (inserted < 2044) {
               int key = key(x, y, z);
               int slot = hash(key);

               while (data.getInt(32 + slot * 8 + 4) != 0) {
                  slot = (slot + 1) % 2044;
               }

               data.putInt(32 + slot * 8, key);
               data.putFloat(32 + slot * 8 + 4, opacity);
               inserted++;
            }
         }
      }

      data.putFloat(28, count == 0 ? 1.0F : total / count);
      data.putInt(12, count > 2044 ? 1 : 0);
      data.position(0);
      data.limit(16384);
   }

   public static float lookup(ByteBuffer data, int x, int y, int z) {
      if (x >= -512 && x <= 511 && y >= -512 && y <= 511 && z >= -512 && z <= 511) {
         int key = key(x, y, z);
         int slot = hash(key);

         for (int probe = 0; probe < 2044; probe++) {
            int offset = 32 + slot * 8;
            if (data.getInt(offset + 4) == 0) {
               return data.getInt(12) != 0 ? data.getFloat(28) : 1.0F;
            }

            if (data.getInt(offset) == key) {
               return data.getFloat(offset + 4);
            }

            slot = (slot + 1) % 2044;
         }

         return data.getInt(12) != 0 ? data.getFloat(28) : 1.0F;
      } else {
         return 1.0F;
      }
   }
}
