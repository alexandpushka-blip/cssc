package tech.templar.features.module.misc;

import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import tech.templar.Templar;
import tech.templar.base.module.Category;
import tech.templar.base.event.Event;
import tech.templar.util.player.Friend;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.event.Packet;

@ModuleInfo(name = "AutoTpaccept", category = Category.Misc)
public class AutoTpaccept extends Module {
   @Override
   public void onEvent(Event event) {
      if (event instanceof Packet e) {
         if (mc.player == null) {
            return;
         }

         if (e.getPacket() instanceof ClientboundSystemChatPacket p) {
            String raw = p.content().getString();
            if (raw.contains("телепортироваться")
               || raw.contains("has requested teleport")
               || raw.contains("просит к вам телепортироваться")
               || raw.contains("запрашивает телепорт к вам")) {
               boolean yes = false;

               for (Friend friend : Templar.getInstance().getFriendManager().getFriends()) {
                  if (raw.contains(friend.getName())) {
                     yes = true;
                     break;
                  }
               }

               if (!yes) {
                  return;
               }

               mc.getConnection().sendCommand("tpaccept");
            }
         }
      }
   }
}
