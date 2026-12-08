package tech.templar.render;

import net.minecraft.world.phys.Vec3;

/** Four camera-facing comets with continuous, tapered trails and a shared theme color. */
public final class GhostsRenderer {
   public static final int COUNT = 4;
   public static final int SAMPLES = 176;
   public static final double PERIOD_SECONDS = 1.18;
   public static final double TAIL_ARC = Math.toRadians(210.0);
   private static final float SIZE_MULTIPLIER = 1.6F;
   private static final double[] PHASES = {0.0, 1.37, 3.24, 5.09};
   private static final double[] DIRECTIONS = {1.0, -1.0, 1.0, -1.0};
   private static final double[] VERTICAL_REACH = {0.075, 0.24, 0.31, 0.50};
   private static final double[] VERTICAL_PHASES = {0.18, 1.05, -0.55, 0.65};
   private final Sample point = new Sample();

   public void render(Vec3 center, float width, float height, float depth, float visibility, int color) {
      if (visibility <= 0.001F) return;
      double seconds = Math.floorMod(System.nanoTime(), 1_180_000_000L) / 1.0E9;
      RenderGlowingUtil.begin();
      for (int ghost = 0; ghost < COUNT; ghost++) {
         for (int step = SAMPLES - 1; step >= 0; step--) {
            // Extra samples near the head merge into a broad, soft mass instead of a single dot.
            float along = (float)Math.pow(step / (double)(SAMPLES - 1), 1.25);
            sample(ghost, seconds, along, width, height, depth, visibility, this.point);
            double x = center.x + RenderGlowingUtil.rightX * this.point.x
               + RenderGlowingUtil.upX * this.point.y + RenderGlowingUtil.forwardX * this.point.z;
            double y = center.y + RenderGlowingUtil.rightY * this.point.x
               + RenderGlowingUtil.upY * this.point.y + RenderGlowingUtil.forwardY * this.point.z;
            double z = center.z + RenderGlowingUtil.rightZ * this.point.x
               + RenderGlowingUtil.upZ * this.point.y + RenderGlowingUtil.forwardZ * this.point.z;
            RenderGlowingUtil.emit(x, y, z, this.point.halfSize * 1.7F, 0.0F,
               RenderGlowingUtil.withAlpha(color, this.point.opacity * 0.065F));
            RenderGlowingUtil.emit(x, y, z, this.point.halfSize * 0.62F, 0.0F,
               RenderGlowingUtil.withAlpha(RenderGlowingUtil.lift(color, this.point.coreLightness), this.point.opacity * 0.22F));
         }
      }
      RenderGlowingUtil.flush(RenderGlowingUtil.BLOOM, true);
   }

   /** Local camera-space shape, independent of hit state, frame rate and target history. */
   public static void sample(int ghost, double seconds, float along, float width, float height, float depth,
                             float visibility, Sample out) {
      double phase = seconds / PERIOD_SECONDS * Math.PI * 2.0;
      double angle = phase * DIRECTIONS[ghost] + PHASES[ghost] - DIRECTIONS[ghost] * TAIL_ARC * along;
      double radius = Math.max(width, depth) * 1.15;
      out.x = (float)(radius * (Math.cos(angle) + 0.20 * Math.sin(angle * 2.0 + ghost * 0.7)));
      out.y = (float)(height * (VERTICAL_REACH[ghost] * Math.sin(angle + VERTICAL_PHASES[ghost])
         + 0.035 * Math.sin(angle * 2.0 + ghost * 0.9)));
      out.z = (float)(Math.max(width, depth) * 0.20 * Math.sin(angle + ghost * 0.6));
      float tail = 1.0F - along;
      float scale = Math.clamp((float)Math.sqrt(width * depth) / 0.6F, 0.3F, 2.4F);
      float fade = Math.clamp(visibility, 0.0F, 1.0F);
      out.halfSize = (float)(0.004 + 0.10 * Math.pow(tail, 1.4) + 0.045 * Math.exp(-along * 20.0)) * scale * fade * SIZE_MULTIPLIER;
      out.opacity = (float)Math.pow(tail, 1.45) * fade;
      out.coreLightness = (float)(0.40 * Math.exp(-along * 22.0));
   }

   public static final class Sample {
      public float x;
      public float y;
      public float z;
      public float halfSize;
      public float opacity;
      public float coreLightness;
   }
}
