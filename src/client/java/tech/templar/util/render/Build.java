package tech.templar.util.render;

import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.IdentityHashMap;
import net.minecraft.client.resources.model.geometry.BakedQuad;

public final class Build {
   public final LongSet blocks;
   public final boolean gpuAnimation;
   public boolean transparentOutput;
   public final IdentityHashMap<BakedQuad, BakedQuad> quads = new IdentityHashMap<>();

   public Build(LongSet blocks, boolean gpuAnimation) {
      this.blocks = blocks;
      this.gpuAnimation = gpuAnimation;
   }
}
