package tech.templar.world;
import tech.templar.util.render.Build;
import tech.templar.util.render.UpdateUtil;

import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.core.BlockPos;

public final class BlockSelection {
   public static final float ALPHA = 0.15F;
   public static volatile LongSet selected = LongSets.EMPTY_SET;
   public static final ThreadLocal<Build> BUILD = new ThreadLocal<>();

   public static void publish(LongSet blocks) {
      selected = LongSets.unmodifiable(blocks);
   }

   public static LongSet selected() {
      return selected;
   }

   public static Build beginBuild() {
      return beginBuild(false);
   }

   public static Build beginBuild(boolean gpuAnimation) {
      Build previous = BUILD.get();
      BUILD.set(selected.isEmpty() ? null : new Build(selected, gpuAnimation));
      return previous;
   }

   public static void endBuild(Build previous) {
      if (previous == null) {
         BUILD.remove();
      } else {
         BUILD.set(previous);
      }
   }

   public static boolean contains(BlockPos pos) {
      return contains(pos.getX(), pos.getY(), pos.getZ());
   }

   public static boolean contains(int x, int y, int z) {
      Build build = BUILD.get();
      return build != null && build.blocks.contains(BlockPos.asLong(x, y, z));
   }

   public static ChunkSectionLayer layer(ChunkSectionLayer original) {
      Build build = BUILD.get();
      return build != null && build.transparentOutput ? ChunkSectionLayer.TRANSLUCENT : original;
   }

   public static int color(int argb) {
      Build build = BUILD.get();
      return argb & 16777215 | (build != null && build.gpuAnimation ? 1 : Math.round(38.25F)) << 24;
   }

   public static float opacity(BlockPos pos) {
      Build build = BUILD.get();
      return build != null && build.gpuAnimation ? 0.003921569F : UpdateUtil.opacity(pos);
   }

   public static BlockQuadOutput wrap(BlockQuadOutput output, BlockPos pos) {
      if (!contains(pos)) {
         return output;
      }

      Build build = BUILD.get();
      int alpha = Math.round(255.0F * opacity(pos));
      return (x, y, z, quad, instance) -> {
         BakedQuad transparent = build.quads.computeIfAbsent(quad, BlockSelection::translucentQuad);
         int c0 = instance.getColor(0);
         int c1 = instance.getColor(1);
         int c2 = instance.getColor(2);
         int c3 = instance.getColor(3);
         boolean previous = build.transparentOutput;
         instance.setColor(0, c0 & 16777215 | alpha << 24);
         instance.setColor(1, c1 & 16777215 | alpha << 24);
         instance.setColor(2, c2 & 16777215 | alpha << 24);
         instance.setColor(3, c3 & 16777215 | alpha << 24);
         build.transparentOutput = true;

         try {
            output.put(x, y, z, transparent, instance);
         } finally {
            build.transparentOutput = previous;
            instance.setColor(0, c0);
            instance.setColor(1, c1);
            instance.setColor(2, c2);
            instance.setColor(3, c3);
         }
      };
   }

   public static BakedQuad translucentQuad(BakedQuad quad) {
      MaterialInfo material = quad.materialInfo();
      MaterialInfo transparent = new MaterialInfo(
         material.sprite(), ChunkSectionLayer.TRANSLUCENT, material.itemRenderType(), material.tintIndex(), material.shade(), material.lightEmission()
      );
      return new BakedQuad(
         quad.position0(),
         quad.position1(),
         quad.position2(),
         quad.position3(),
         quad.packedUV0(),
         quad.packedUV1(),
         quad.packedUV2(),
         quad.packedUV3(),
         quad.direction(),
         transparent
      );
   }
}
