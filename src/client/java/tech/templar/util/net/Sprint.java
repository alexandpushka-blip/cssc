package tech.templar.util.net;
import tech.templar.base.event.Event;

import lombok.Generated;

public class Sprint extends Event {
   public boolean sprinting;

   @Generated
   public void setSprinting(boolean sprinting) {
      this.sprinting = sprinting;
   }

   @Generated
   public boolean isSprinting() {
      return this.sprinting;
   }

   @Generated
   public Sprint(boolean sprinting) {
      this.sprinting = sprinting;
   }
}
