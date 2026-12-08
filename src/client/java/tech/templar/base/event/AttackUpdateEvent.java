package tech.templar.base.event;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventPhase;

import lombok.Generated;

public class AttackUpdateEvent extends Event {
   public final EventPhase type;

   @Generated
   public EventPhase getType() {
      return this.type;
   }

   @Generated
   public AttackUpdateEvent(EventPhase type) {
      this.type = type;
   }
}
