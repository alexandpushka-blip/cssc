import tech.templar.render.TargetHitFeedback;

public final class CombatFeedbackVerification {
   private static final long MS = 1_000_000L;

   public static void main(String[] args) {
      verifyDamageFeedback();
      TriggerBotVerification.verify();
      System.out.println("PASS: hit feedback; trigger attack windows, sprint reset and post-hit cooldown");
   }

   private static void verifyDamageFeedback() {
      TargetHitFeedback feedback = new TargetHitFeedback();
      Object first = new Object(), second = new Object();
      require(feedback.update(first, 0, 20.0F, 0L) == 0.0F, "Unhurt target flashes");
      require(feedback.update(first, 10, 18.0F, 100 * MS) == 1.0F, "Hit does not reach full red immediately");
      require(feedback.update(first, 8, 18.0F, 200 * MS) == 1.0F, "Flash is too brief");
      float fading = feedback.update(first, 0, 18.0F, 400 * MS);
      require(Math.abs(fading - 0.5F) < 0.001F, "Damage pulse does not fade smoothly after hurtTime ends");
      require(feedback.update(first, 0, 18.0F, 600 * MS) == 0.0F, "Damage pulse does not return to theme");
      require(feedback.update(first, 0, 16.0F, 610 * MS) == 1.0F, "Health-only damage is ignored");
      require(feedback.update(first, 0, 16.0F, 800 * MS) < 1.0F, "Damage pulse remains stuck");
      require(feedback.update(first, 0, 14.0F, 810 * MS) == 1.0F, "Repeated damage does not renew pulse");
      require(feedback.update(second, 0, 20.0F, 820 * MS) == 0.0F, "New target inherits the old red flash");
      require(feedback.update(second, 5, 20.0F, 830 * MS) == 1.0F, "hurtTime without health update is ignored");
      feedback.reset();
      require(feedback.update(second, 0, 20.0F, 840 * MS) == 0.0F, "Reset retains flash");
      require(feedback.update(null, 10, 0.0F, 850 * MS) == 0.0F, "Missing target flashes");
      for (int theme : new int[]{0xFF72C8EA, 0xFFB28BEA, 0xFF79D59B, 0xFFECA1C9, 0x80FFFFFF}) {
         require(TargetHitFeedback.tint(theme, 0.0F) == theme, "Disabled tint changes the theme");
         int red = TargetHitFeedback.tint(theme, 1.0F);
         require((red & 0xFFFFFF) == (TargetHitFeedback.HIT_COLOR & 0xFFFFFF), "Theme masks the hit color");
         require((red >>> 24) == (theme >>> 24), "Tint changes effect opacity");
      }
      // Different render rates must produce the same pulse at the same elapsed time.
      for (int fps : new int[]{30, 60, 144, 240}) {
         feedback.reset();
         feedback.update(first, 10, 18.0F, 0L);
         for (int frame = 1; frame * 1_000_000_000L / fps < 300 * MS; frame++) {
            feedback.update(first, Math.max(0, 10 - frame * 20 / fps), 18.0F, frame * 1_000_000_000L / fps);
         }
         require(Math.abs(feedback.update(first, 0, 18.0F, 300 * MS) - fading) < 0.001F,
            "Hit response depends on render rate");
      }
   }

   private static void require(boolean condition, String message) {
      if (!condition) throw new AssertionError(message);
   }
}
