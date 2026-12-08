package tech.templar.features.module.player;

import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import tech.templar.base.module.Category;
import tech.templar.base.event.Event;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.event.Packet;
import tech.templar.base.setting.Targets;

@ModuleInfo(name = "NoPush", category = Category.Player)
public class NoPush extends Module {
   public final Targets objects = new Targets("Обьекты")
      .values(new Glow("Игроки").defaultValue(true), new Glow("Блоки").defaultValue(true), new Glow("Удочки").defaultValue(true));

   public Targets getObjects() {
      return this.objects;
   }

   @Override
   public void onEvent(Event event) {
      if (this.objects.isEnabled("Удочки")) {
         if (event instanceof Packet e && e.getPacket() instanceof ClientboundEntityEventPacket p && p.getEventId() == 31) {
            e.cancel();
         }
      }
   }
}
