package tech.templar.util.combat;

public final class ConsumptionScaleUtil {
   public static float consumptionScale(boolean enabled, float percent) {
      if (!enabled) {
         return 1.0F;
      } else {
         return Float.isFinite(percent) ? Math.clamp(percent / 100.0F, 0.0F, 1.0F) : 1.0F;
      }
   }

   public static boolean allow(boolean onlyDuringSwing, boolean mainHand, boolean swinging, float progress, float previousProgress) {
      return !onlyDuringSwing || mainHand && (swinging || progress > 0.0F || previousProgress > 0.0F);
   }
}
