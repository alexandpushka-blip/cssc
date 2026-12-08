package tech.templar.util.render;
import tech.templar.util.world.Queue;

import net.minecraft.core.BlockPos;

public class VisualData extends Queue {
   public VisualData(BlockPos blockPos, float r, float g, float b) {
      super(blockPos, r, g, b);
   }
}
