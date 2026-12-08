package tech.templar.util.io;

import net.minecraft.core.BlockPos;

public class Open {
   public final BlockPos pos;
   public final double gCost;
   public final double hCost;
   public final double fCost;
   public final Open parent;

   public Open(BlockPos pos, double gCost, double hCost, Open parent) {
      this.pos = pos;
      this.gCost = gCost;
      this.hCost = hCost;
      this.fCost = gCost + hCost;
      this.parent = parent;
   }
}
