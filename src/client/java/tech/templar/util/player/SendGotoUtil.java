package tech.templar.util.player;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.Settings;
import baritone.api.pathing.goals.GoalBlock;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class SendGotoUtil {
   public static boolean sendGoto(Vec3 target) {
      IBaritone baritone = baritone();
      if (baritone == null) {
         return false;
      }

      applyLookSettings();
      baritone.getCustomGoalProcess().setGoalAndPath(new GoalBlock(Mth.floor(target.x), Mth.floor(target.y), Mth.floor(target.z)));
      return true;
   }

   public static void stopFollow() {
      IBaritone baritone = baritone();
      if (baritone != null) {
         baritone.getPathingBehavior().cancelEverything();
      }
   }

   public static IBaritone baritone() {
      return BaritoneAPI.getProvider() == null ? null : BaritoneAPI.getProvider().getPrimaryBaritone();
   }

   public static void applyLookSettings() {
      try {
         Settings settings = BaritoneAPI.getSettings();
         settings.freeLook.value = false;
         settings.blockFreeLook.value = false;
         settings.smoothLook.value = true;
         settings.antiCheatCompatibility.value = true;
      } catch (Throwable throwable) {
      }
   }
}
