package tech.templar.base.event;
import tech.templar.base.setting.Bind;
import tech.templar.base.event.Event;

import lombok.Generated;

public class GetBindEvent extends Event {
   public Bind bind;

   @Generated
   public Bind getBind() {
      return this.bind;
   }

   @Generated
   public GetBindEvent(Bind bind) {
      this.bind = bind;
   }
}
