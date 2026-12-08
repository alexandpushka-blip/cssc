package tech.templar.util.mods;

import punchy.api.PunchyApi;
import tech.templar.features.module.visuals.SwingAnimations;

/** Uses the supplied Punchy engine, including its arm models, poses and animation resources. */
public final class PunchyBridge {
   private static boolean initialized;

   private PunchyBridge() {
   }

   public static void bootstrap() {
      if (initialized) return;
      initialized = true;
      PunchyApi.disable("templar:swing_animations", () -> !isActive());
   }

   public static boolean isActive() {
      SwingAnimations animations = SwingAnimations.getInstance();
      return animations != null && animations.isEnabled() && animations.isMode("Punchy");
   }
}
