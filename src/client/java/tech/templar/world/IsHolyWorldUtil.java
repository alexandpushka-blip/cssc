package tech.templar.world;
import tech.templar.util.text.ClientText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public final class IsHolyWorldUtil {
   public static final Minecraft mc = Minecraft.getInstance();
   public static final String ANARCHY_OPEN = "#";
   public static final String ANARCHY_CLOSE = " -◆-";
   public static final DisplaySlot[] SLOTS = new DisplaySlot[]{DisplaySlot.SIDEBAR, DisplaySlot.LIST};
   public static Object pvpLevel;
   public static boolean serverPvpMode;

   public static boolean isHolyWorld() {
      String brand = mc.getConnection() != null && mc.getConnection().serverBrand() != null ? mc.getConnection().serverBrand().toLowerCase() : "";
      ServerData server = mc.getCurrentServer();
      String meta = server == null
         ? ""
         : ((server.ip == null ? "" : server.ip) + " " + (server.name == null ? "" : server.name) + " " + (server.motd == null ? "" : server.motd.getString()))
            .toLowerCase();
      String hay = brand + " " + meta;
      return hay.contains("holyworld") || hay.contains("holywоrld") || hay.contains("leaf") || hay.contains("vk.com/idwok");
   }

   public static int currentAnarchy() {
      if (mc.level == null) {
         return -1;
      }

      Scoreboard sb = mc.level.getScoreboard();

      for (DisplaySlot slot : SLOTS) {
         Objective objective = sb.getDisplayObjective(slot);
         if (objective != null) {
            for (PlayerScoreEntry entry : sb.listPlayerScores(objective)) {
               String num = between(decorate(sb, entry), "#", " -◆-");
               if (num != null && !num.isBlank()) {
                  try {
                     return Integer.parseInt(num.trim());
                  } catch (NumberFormatException numberFormatException) {
                  }
               }
            }
         }
      }

      return -1;
   }

   public static void handleSystemMessage(Component message) {
      syncPvpLevel();
      if (message != null && mc.level != null) {
         String raw = ChatFormatting.stripFormatting(message.getString());
         if (raw != null) {
            String line = raw.toLowerCase(Locale.ROOT).replace('ё', 'е');
            if (isPvpExitMessage(line)) {
               serverPvpMode = false;
            } else if (isPvpEnterMessage(line)) {
               serverPvpMode = true;
            }
         }
      }
   }

   public static boolean isPvp() {
      syncPvpLevel();
      if (serverPvpMode) {
         return true;
      }

      if (mc.level == null) {
         return false;
      }

      Scoreboard sb = mc.level.getScoreboard();

      for (DisplaySlot slot : SLOTS) {
         Objective objective = sb.getDisplayObjective(slot);
         if (objective != null) {
            for (PlayerScoreEntry entry : sb.listPlayerScores(objective)) {
               String line = decorate(sb, entry).toLowerCase();
               if (line.contains("pvp") || line.contains("пвп")) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   public static void syncPvpLevel() {
      if (pvpLevel != mc.level) {
         pvpLevel = mc.level;
         serverPvpMode = false;
      }
   }

   public static boolean isPvpEnterMessage(String line) {
      return !hasPvpMarker(line)
         ? false
         : line.contains("вошли")
            || line.contains("активирован")
            || line.contains("начался")
            || line.contains("начат")
            || line.contains("entered")
            || line.contains("now in combat");
   }

   public static boolean isPvpExitMessage(String line) {
      return !hasPvpMarker(line)
         ? false
         : line.contains("вышли")
            || line.contains("покинули")
            || line.contains("завершен")
            || line.contains("окончен")
            || line.contains("отключен")
            || line.contains("истек")
            || line.contains("left")
            || line.contains("no longer");
   }

   public static boolean hasPvpMarker(String line) {
      return line.contains("pvp") || line.contains("пвп") || line.contains("режим боя") || line.contains("combat");
   }

   public static List<String> dump() {
      List<String> out = new ArrayList<>();
      if (mc.level == null) {
         return out;
      }

      Scoreboard sb = mc.level.getScoreboard();

      for (DisplaySlot slot : SLOTS) {
         Objective objective = sb.getDisplayObjective(slot);
         if (objective == null) {
            out.add(slot.name() + ClientText.label(": <нет объектива>"));
         } else {
            int i = 0;

            for (PlayerScoreEntry entry : sb.listPlayerScores(objective)) {
               out.add(slot.name() + "[" + i++ + "] " + decorate(sb, entry));
            }

            if (i == 0) {
               out.add(slot.name() + ClientText.label(": <пусто>"));
            }
         }
      }

      return out;
   }

   public static String decorate(Scoreboard sb, PlayerScoreEntry entry) {
      PlayerTeam team = sb.getPlayersTeam(entry.owner());
      Component decorated = PlayerTeam.formatNameForTeam(team, entry.ownerName());
      return decorated.getString();
   }

   public static String between(String s, String open, String close) {
      int i = s.indexOf(open);
      if (i < 0) {
         return null;
      }

      int j = s.indexOf(close, i + open.length());
      return j < 0 ? null : s.substring(i + open.length(), j);
   }
}
