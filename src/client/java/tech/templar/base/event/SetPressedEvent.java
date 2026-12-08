package tech.templar.base.event;
import tech.templar.base.event.Event;

import lombok.Generated;

public class SetPressedEvent extends Event {
   public boolean pressed;

   @Generated
   public void setPressed(boolean pressed) {
      this.pressed = pressed;
   }

   @Generated
   public boolean isPressed() {
      return this.pressed;
   }

   @Generated
   public SetPressedEvent(boolean pressed) {
      this.pressed = pressed;
   }
}
