package tech.templar.base.event;
import tech.templar.base.event.Event;

import lombok.Generated;

public class SetConditionEvent extends Event {
   public boolean condition;

   @Generated
   public void setCondition(boolean condition) {
      this.condition = condition;
   }

   @Generated
   public boolean isCondition() {
      return this.condition;
   }

   @Generated
   public SetConditionEvent(boolean condition) {
      this.condition = condition;
   }
}
