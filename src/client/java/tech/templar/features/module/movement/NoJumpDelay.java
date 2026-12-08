package tech.templar.features.module.movement;

import tech.templar.base.module.Category;
import tech.templar.base.event.Event;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.event.SkipEvent;

@ModuleInfo(name = "NoJumpDelay", category = Category.Movement, desc = "Убирает задержку на прыжок")
public class NoJumpDelay extends Module {
   @Override
   public void onEvent(Event event) {
      if (event instanceof SkipEvent) {
         if (mc.player == null) {
            return;
         }

         mc.player.noJumpDelay = 0;
      }
   }
}
