package tech.templar.util.render;
import tech.templar.render.AnimatedShaderCache;
import tech.templar.render.Camera;
import tech.templar.world.BlockSelection;
import tech.templar.world.ChunkCellCollector;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.features.module.combat.CrystalAura;

public final class UpdateUtil {
   public static ClientLevel level;
   public static long lastUpdate;
   public static long frameTime;
   public static final Fade FADE = new Fade();

   public static void update(net.minecraft.client.Camera camera, DeltaTracker delta) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != level) {
         FADE.reset();
         AnimatedShaderCache.resetWorld();
         BlockSelection.publish(LongSets.EMPTY_SET);
         level = mc.level;
         lastUpdate = 0L;
      }

      long now = System.nanoTime();
      frameTime = now;
      if (mc.level != null && camera.isInitialized() && camera.entity() != null) {
         if (lastUpdate == 0L || now - lastUpdate >= 50000000L) {
            lastUpdate = now;
            LongSet next = new LongOpenHashSet();
            Templar client = Templar.getInstance();
            if (client != null && client.getModuleManager() != null) {
               CrystalAura aura = client.getModuleManager().find(CrystalAura.class);
               if (aura != null) {
                  next.addAll(ChunkCellCollector.collectView(aura.getTransparencyBounds(), camera.position()));
               }
            }

            if (FADE.retarget(next, now)) {
               replace(FADE.retained());
            }
         }

         finishFrame(camera, now);
      } else {
         FADE.retarget(LongSets.EMPTY_SET, now);
         lastUpdate = 0L;
         finishFrame(camera, now);
      }
   }

   public static void invalidate() {
      lastUpdate = 0L;
   }

   public static void finishFrame(net.minecraft.client.Camera camera, long now) {
      if (FADE.advance(now)) {
         replace(FADE.retained());
      }

      AnimatedShaderCache.beginFrame(FADE, camera.position(), now);
   }

   public static float opacity(BlockPos pos) {
      long key = pos.asLong();
      return FADE.transitions().containsKey(key) ? FADE.opacity(key, frameTime) : 0.15F;
   }

   public static void replace(LongSet next) {
      LongSet previous = BlockSelection.selected();
      if (!previous.equals(next)) {
         BlockSelection.publish(next);
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && mc.level == level && mc.levelExtractor != null) {
            LongIterator longIterator = ChunkCellCollector.changedSections(previous, next).iterator();

            while (longIterator.hasNext()) {
               long section = (Long)longIterator.next();
               mc.levelExtractor.setSectionDirty(SectionPos.x(section), SectionPos.y(section), SectionPos.z(section));
            }
         }
      }
   }
}
