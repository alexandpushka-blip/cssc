package tech.templar.features.module.combat;

import com.mojang.authlib.GameProfile;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import tech.templar.base.module.Category;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.Event;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.event.Packet;

@ModuleInfo(name = "AntiBot", category = Category.Combat)
public class AntiBot extends Module {
   public final Set<UUID> susPlayers = ConcurrentHashMap.newKeySet();
   public static final Map<UUID, Boolean> botsMap = new HashMap<>();

   @Override
   public void onEvent(Event event) {
      if (mc.player != null && mc.level != null) {
         if (event instanceof TickEvent && pc.ticksAfterJoin > 25) {
            for (Iterator<UUID> it = this.susPlayers.iterator(); it.hasNext(); it.remove()) {
               UUID susPlayer = it.next();
               Player entity = this.findPlayer(susPlayer);
               if (entity == null) {
                  botsMap.remove(susPlayer);
                  continue;
               }

               try {
                  UUID nameUuid = UUID.fromString(entity.getGameProfile().name());
                  botsMap.put(susPlayer, !entity.getUUID().equals(nameUuid));
               } catch (IllegalArgumentException e) {
                  // A normal player name is not a UUID; don't remove or reject that player.
                  botsMap.put(susPlayer, false);
               }
            }
         }

         if (event instanceof Packet e && e.getPacket() instanceof ClientboundPlayerInfoUpdatePacket p && pc.ticksAfterJoin > 25) {
            for (Entry entry : p.entries()) {
               GameProfile profile = entry.profile();
               if (profile != null) {
                  UUID profileId = profile.id();
                  if (!botsMap.containsKey(profileId) && !this.susPlayers.contains(profileId)) {
                     boolean invalid = profile.properties().isEmpty() && entry.latency() == 0;
                     if (invalid) {
                        this.susPlayers.add(profileId);
                     }
                  }
               }
            }
         }
      }
   }

   public Player findPlayer(UUID uuid) {
      for (Player player : mc.level.players()) {
         if (player.getUUID().equals(uuid)) {
            return player;
         }
      }

      return null;
   }

   public static boolean isBot(Entity entity) {
      return entity instanceof Player && botsMap.getOrDefault(entity.getUUID(), false);
   }
}
