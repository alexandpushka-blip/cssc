package tech.templar.base.event;
import tech.templar.base.event.Event;

import lombok.Generated;

public class SetSpeedEvent extends Event {
   public float speed;

   @Generated
   public void setSpeed(float speed) {
      this.speed = speed;
   }

   @Generated
   public float getSpeed() {
      return this.speed;
   }

   @Generated
   public SetSpeedEvent(float speed) {
      this.speed = speed;
   }
}
