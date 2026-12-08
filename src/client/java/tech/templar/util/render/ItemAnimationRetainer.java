package tech.templar.util.render;
import tech.templar.render.FontGenerationUtil;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.List;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import tech.templar.base.mixins.IItemStackRenderState;

public final class ItemAnimationRetainer {
   public static final int CAPACITY = 256;
   public final HashMap<List<?>, Boolean> fits = new HashMap<>();
   public long generation = FontGenerationUtil.fontGeneration();

   public static boolean canRetainAnimation(TrackingItemStackRenderState state) {
      return hasOnlyCuboids(state, true);
   }

   public static boolean hasOnlyPlainCuboids(TrackingItemStackRenderState state) {
      return hasOnlyCuboids(state, false);
   }

   public static boolean hasOnlyCuboids(TrackingItemStackRenderState state, boolean allowGlint) {
      if (state.getClass() != TrackingItemStackRenderState.class) {
         return false;
      }

      if (state.getModelIdentity() instanceof List<?> key && !key.isEmpty()) {
         boolean cuboid = false;

         for (int i = 0; i < key.size(); i++) {
            Object part = key.get(i);
            if (part != null && part.getClass() == CuboidItemModelWrapper.class) {
               cuboid = true;
            } else if (part instanceof FoilType foil) {
               if (!allowGlint && foil != FoilType.NONE) {
                  return false;
               }
            } else if (!(part instanceof Integer)) {
               return false;
            }
         }

         return cuboid;
      } else {
         return false;
      }
   }

   public boolean canBatch(ItemStackRenderState state) {
      if (state.getClass() != TrackingItemStackRenderState.class
         || state.isEmpty()
         || !(!state.isOversizedInGui() && state instanceof IItemStackRenderState access)
         || access.templar$getDisplayContext() != ItemDisplayContext.GUI) {
         return false;
      } else {
         if ((RenderSystem.getModelViewStack().properties() & 4) == 0) {
            return false;
         }

         TrackingItemStackRenderState tracked = (TrackingItemStackRenderState)state;
         if (!hasOnlyPlainCuboids(tracked)) {
            return false;
         }

         List<?> key = (List<?>)tracked.getModelIdentity();
         long current = FontGenerationUtil.fontGeneration();
         if (this.generation != current) {
            this.fits.clear();
            this.generation = current;
         }

         Boolean hit = this.fits.get(key);
         if (hit != null) {
            return hit;
         }

         AABB box = state.getModelBoundingBox();
         boolean result = box != null
            && box.minX >= -0.5
            && box.maxX <= 0.5
            && box.minY >= -0.5
            && box.maxY <= 0.5
            && Double.isFinite(box.minZ)
            && Double.isFinite(box.maxZ);
         if (this.fits.size() == 256) {
            this.fits.clear();
         }

         this.fits.put(List.copyOf(key), result);
         return result;
      }
   }
}
