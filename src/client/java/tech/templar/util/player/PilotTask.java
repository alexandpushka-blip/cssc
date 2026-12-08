package tech.templar.util.player;
import tech.templar.world.Block;
import tech.templar.world.Entity;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;

public final class PilotTask {
   public final PilotTaskType kind;
   public final net.minecraft.world.level.block.Block block;
   public final String blockId;
   public final int targetCount;
   public final int baselineCount;
   public final BlockPos pos;
   public final Predicate<net.minecraft.world.entity.Entity> entityFilter;
   public final BlockPos pos2;

   public PilotTask(
      PilotTaskType kind,
      net.minecraft.world.level.block.Block block,
      String blockId,
      int targetCount,
      int baselineCount,
      BlockPos pos,
      Predicate<net.minecraft.world.entity.Entity> entityFilter,
      BlockPos pos2
   ) {
      this.kind = kind;
      this.block = block;
      this.blockId = blockId;
      this.targetCount = targetCount;
      this.baselineCount = baselineCount;
      this.pos = pos;
      this.entityFilter = entityFilter;
      this.pos2 = pos2;
   }
}
