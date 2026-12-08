package tech.templar.neuro;

/** Numeric contract shared by the recorder, policy and the independent Python trainer. */
public final class NeuroMath {
   public static final String[] FEATURE_ORDER = {
      "prev_error_yaw", "prev_error_pitch", "error_delta_yaw", "error_delta_pitch",
      "target_delta_yaw", "target_delta_pitch", "last_yaw", "last_pitch", "prior_yaw", "prior_pitch",
      "relative_error_yaw", "relative_error_pitch", "log_distance", "log_half_width", "prev_on", "attack_age", "freeze"
   };
   private NeuroMath() { }
   public record Geometry(double yaw, double pitch, double halfWidth, double halfHeight, double distance) { }
   public static double clamp(double x, double lo, double hi) { return Math.max(lo, Math.min(hi, x)); }
   public static double wrap(double x) { return x - Math.floor((x + 180.0) / 360.0) * 360.0; }
   public static double asinh(double x) { return Math.copySign(Math.log(Math.abs(x) + Math.hypot(x, 1.0)), x); }
   public static double sigmoid(double x) { return x >= 0 ? 1.0 / (1.0 + Math.exp(-x)) : Math.exp(x) / (1.0 + Math.exp(x)); }
   public static boolean still(double yaw, double pitch) { return Math.abs(yaw) < 1.0E-9 && Math.abs(pitch) < 1.0E-9; }
   public static double mouseStep(double sensitivity) { return 1.2 * Math.pow(0.6 * sensitivity + 0.2, 3); }
   public static Geometry geometry(double rx, double ry, double rz, double width, double height, double distance) {
      double horizontal = Math.max(0.05, Math.hypot(rx, rz));
      return new Geometry(wrap(Math.toDegrees(Math.atan2(rz, rx)) - 90.0), -Math.toDegrees(Math.atan2(ry, horizontal)),
         Math.max(0.5, Math.toDegrees(Math.atan2(width * 0.5, horizontal))),
         Math.max(0.5, Math.toDegrees(Math.atan2(height * 0.5, horizontal))), distance);
   }
   public static double[] features(double errorYaw, double errorPitch, double olderErrorYaw, double olderErrorPitch,
                                   double targetYawDelta, double targetPitchDelta, double lastYaw, double lastPitch,
                                   double priorYaw, double priorPitch, Geometry g, boolean on, int age, int freeze, int freezeCut) {
      double[] x = {errorYaw, errorPitch, wrap(errorYaw - olderErrorYaw), errorPitch - olderErrorPitch,
         targetYawDelta, targetPitchDelta, lastYaw, lastPitch, priorYaw, priorPitch,
         errorYaw / g.halfWidth, errorPitch / g.halfHeight,
         Math.log(Math.max(g.distance, 0.05) + 0.5) / 2.0, Math.log(g.halfWidth) / 3.0,
         on ? 1.0 : 0.0, Math.min(20, age) / 20.0, Math.min(freezeCut, freeze) / (double)freezeCut};
      for (int i = 0; i < 12; i++) x[i] = asinh(x[i]) / 3.0;
      return x;
   }
}
