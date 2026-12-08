package tech.templar.base.event;
import tech.templar.base.event.Event;

import lombok.Generated;
import net.minecraft.world.InteractionHand;

public class UseItemEvent extends Event {
   public InteractionHand hand;

   @Generated
   public InteractionHand getHand() {
      return this.hand;
   }

   @Generated
   public UseItemEvent(InteractionHand hand) {
      this.hand = hand;
   }
}
