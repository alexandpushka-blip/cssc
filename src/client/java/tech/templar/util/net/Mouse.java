package tech.templar.util.net;
import tech.templar.base.setting.Bind;
import tech.templar.base.event.GetBindEvent;

public class Mouse extends GetBindEvent {
   public Mouse(Bind bind) {
      super(bind);
   }
}
