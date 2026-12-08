package tech.templar.base.event;
import tech.templar.base.event.Event;

import lombok.Generated;
import net.minecraft.core.BlockPos;

public class WebInsidePreEvent extends Event {
   public final BlockPos pos;

   @Generated
   public BlockPos getPos() {
      return this.pos;
   }

   @Generated
   public WebInsidePreEvent(BlockPos pos) {
      this.pos = pos;
   }
}
