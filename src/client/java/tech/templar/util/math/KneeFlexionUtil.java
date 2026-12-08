package tech.templar.util.math;

public final class KneeFlexionUtil {
   public static float kneeFlexion(float legAngle) {
      float swing = Math.max(0.0F, -legAngle) * 0.72F + Math.max(0.0F, Math.abs(legAngle) - 0.55F) * 0.3F;
      return Math.min(1.05F, swing);
   }

   public static float handOffsetY(float handY, float armPivotY) {
      return handY - armPivotY;
   }
}
