package tech.templar.base.event;

import lombok.Generated;

public class Event {
   public boolean cancelled;

   public Event post() {
      EventBus.post(this);
      return this;
   }

   public void cancel() {
      this.cancelled = true;
   }

   @Generated
   public boolean isCancelled() {
      return this.cancelled;
   }
}
