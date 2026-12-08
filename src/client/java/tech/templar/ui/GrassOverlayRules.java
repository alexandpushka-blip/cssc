package tech.templar.ui;
import tech.templar.world.Block;

import com.mojang.blaze3d.vertex.QuadInstance;
import java.lang.reflect.Method;
import java.util.Set;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import tech.templar.features.module.visuals.CustomWorld;

public final class GrassOverlayRules {
   public static final int TAG_PLANT = 254;
   public static final int TAG_LEAF = 253;
   public static final int TAG_VINE = 252;
   public static final int NONE = 0;
   public static final int GROUND = 1;
   public static final int LEAF = 2;
   public static final int HANGING = 3;
   public static final int VINE = 4;
   public static final Set<net.minecraft.world.level.block.Block> GROUND_BLOCKS = Set.of(
      Blocks.SHORT_GRASS,
      Blocks.FERN,
      Blocks.DEAD_BUSH,
      Blocks.BUSH,
      Blocks.SHORT_DRY_GRASS,
      Blocks.TALL_DRY_GRASS,
      Blocks.TALL_GRASS,
      Blocks.LARGE_FERN,
      Blocks.SUGAR_CANE,
      Blocks.BAMBOO,
      Blocks.BAMBOO_SAPLING,
      Blocks.TWISTING_VINES,
      Blocks.TWISTING_VINES_PLANT,
      Blocks.CRIMSON_ROOTS,
      Blocks.WARPED_ROOTS,
      Blocks.SWEET_BERRY_BUSH,
      Blocks.AZALEA,
      Blocks.FLOWERING_AZALEA,
      Blocks.FIREFLY_BUSH
   );
   public static final Set<net.minecraft.world.level.block.Block> HANGING_BLOCKS = Set.of(
      Blocks.CAVE_VINES,
      Blocks.CAVE_VINES_PLANT,
      Blocks.WEEPING_VINES,
      Blocks.WEEPING_VINES_PLANT,
      Blocks.HANGING_ROOTS,
      Blocks.PALE_HANGING_MOSS,
      Blocks.SPORE_BLOSSOM
   );
   public static Class<?> sodiumQuadClass;
   public static Method sodiumGetY;
   public static Method sodiumGetColor;
   public static Method sodiumSetColor;
   public static boolean sodiumReflectionBroken;

   public static BlockQuadOutput wrap(BlockQuadOutput delegate, BlockState state, BlockPos pos) {
      int kind = kindOf(state);
      return kind == 0 ? delegate : (x, y, z, quad, instance) -> {
         tagVanilla(quad, instance, kind);
         delegate.put(x, y, z, quad, instance);
      };
   }

   public static void tagVanilla(BakedQuad quad, QuadInstance instance, int kind) {
      for (int i = 0; i < 4; i++) {
         float y = quad.position(i).y();

         boolean movable = switch (kind) {
            case 1 -> y >= 0.5F;
            case 3 -> y <= 0.5F;
            default -> true;
         };
         if (movable) {
            int tag = kind == 2 ? 253 : (kind == 4 ? 252 : 254);
            instance.setColor(i, withAlpha(instance.getColor(i), tag));
         }
      }
   }

   public static void tagSodium(Object quad, BlockState state) {
      if (quad != null && state != null && !sodiumReflectionBroken) {
         int kind = kindOf(state);
         if (kind != 0) {
            try {
               ensureSodiumAccess(quad.getClass());
               float strength = kind == 1 ? CustomWorld.windGrassStrength() : CustomWorld.windLeavesStrength() * (kind == 4 ? 0.75F : 1.0F);
               int tag = kind == 1
                  ? 128 + Math.round(Math.max(0.0F, Math.min(strength, 1.0F)) * 62.0F)
                  : 192 + Math.round(Math.max(0.0F, Math.min(strength, 1.0F)) * 61.0F);

               for (int i = 0; i < 4; i++) {
                  float y = ((Number)sodiumGetY.invoke(quad, i)).floatValue();

                  boolean movable = switch (kind) {
                     case 1 -> y - (float)Math.floor(y) >= 0.5F;
                     case 3 -> y - (float)Math.floor(y) <= 0.5F;
                     default -> true;
                  };
                  if (movable) {
                     int color = ((Number)sodiumGetColor.invoke(quad, i)).intValue();
                     sodiumSetColor.invoke(quad, i, withAlpha(color, tag));
                  }
               }
            } catch (Throwable ignored) {
               sodiumReflectionBroken = true;
            }
         }
      }
   }

   public static synchronized void ensureSodiumAccess(Class<?> type) throws ReflectiveOperationException {
      if (sodiumQuadClass != type || sodiumGetY == null) {
         sodiumQuadClass = type;
         sodiumGetY = type.getMethod("getY", int.class);
         sodiumGetColor = type.getMethod("getColor", int.class);
         sodiumSetColor = type.getMethod("setColor", int.class, int.class);
      }
   }

   public static int kindOf(BlockState state) {
      net.minecraft.world.level.block.Block block = state.getBlock();
      if (state.is(BlockTags.LEAVES)) {
         return 2;
      } else if (block == Blocks.VINE) {
         return 4;
      } else if (HANGING_BLOCKS.contains(block) || state.is(BlockTags.CAVE_VINES)) {
         return 3;
      } else {
         return !GROUND_BLOCKS.contains(block) && !state.is(BlockTags.FLOWERS) && !(state.getBlock() instanceof SaplingBlock) && !state.is(BlockTags.CROPS)
            ? 0
            : 1;
      }
   }

   public static int withAlpha(int color, int alpha) {
      return color & 16777215 | alpha << 24;
   }
}
