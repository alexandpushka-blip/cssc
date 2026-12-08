package tech.templar.base.event;
import tech.templar.base.event.Event;

import lombok.Generated;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public class StartDestroyBlockEvent extends Event {
   public final BlockPos blockPos;
   public final Direction direction;

   @Generated
   public BlockPos getBlockPos() {
      return this.blockPos;
   }

   @Generated
   public Direction getDirection() {
      return this.direction;
   }

   @Generated
   public StartDestroyBlockEvent(BlockPos blockPos, Direction direction) {
      this.blockPos = blockPos;
      this.direction = direction;
   }
}
