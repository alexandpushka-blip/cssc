package tech.templar.base.event;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventPhase;

import lombok.Generated;

public class ItemUseEvent extends Event {
   public final EventPhase type;

   @Generated
   public EventPhase getType() {
      return this.type;
   }

   @Generated
   public ItemUseEvent(EventPhase type) {
      this.type = type;
   }
}
