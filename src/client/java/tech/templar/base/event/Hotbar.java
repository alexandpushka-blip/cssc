package tech.templar.base.event;
import tech.templar.base.event.Event;

import lombok.Generated;

public class Hotbar extends Event {
   public int slot;

   @Generated
   public int getSlot() {
      return this.slot;
   }

   @Generated
   public Hotbar(int slot) {
      this.slot = slot;
   }
}
