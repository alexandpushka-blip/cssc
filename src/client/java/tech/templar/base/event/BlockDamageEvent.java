package tech.templar.base.event;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventPhase;

import lombok.Generated;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public class BlockDamageEvent extends Event {
   public final BlockPos blockPos;
   public final Direction direction;
   public final EventPhase type;

   @Generated
   public BlockPos getBlockPos() {
      return this.blockPos;
   }

   @Generated
   public Direction getDirection() {
      return this.direction;
   }

   @Generated
   public EventPhase getType() {
      return this.type;
   }

   @Generated
   public BlockDamageEvent(BlockPos blockPos, Direction direction, EventPhase type) {
      this.blockPos = blockPos;
      this.direction = direction;
      this.type = type;
   }
}
