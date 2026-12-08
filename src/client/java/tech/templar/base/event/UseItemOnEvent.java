package tech.templar.base.event;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventPhase;

import lombok.Generated;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;

public class UseItemOnEvent extends Event {
   public final InteractionHand hand;
   public final BlockHitResult hitResult;
   public final EventPhase type;

   @Generated
   public InteractionHand getHand() {
      return this.hand;
   }

   @Generated
   public BlockHitResult getHitResult() {
      return this.hitResult;
   }

   @Generated
   public EventPhase getType() {
      return this.type;
   }

   @Generated
   public UseItemOnEvent(InteractionHand hand, BlockHitResult hitResult, EventPhase type) {
      this.hand = hand;
      this.hitResult = hitResult;
      this.type = type;
   }
}
