package tech.templar.render;
import tech.templar.render.core.Color;

public final class Wave {
   public static final float HORIZONTAL_PHASE = 0.33F;
   public static final long PERIOD_MS = 700L;
   public final float phase;
   public final float wavelength;
   public final boolean gradient;
   public final float[] low = new float[3];
   public final float[] high = new float[3];

   public Wave(int primary, float rowHeight) {
      this(primary, rowHeight, true);
   }

   public Wave(int primary, float rowHeight, boolean gradient) {
      this.gradient = gradient;
      this.phase = gradient ? (float)(System.currentTimeMillis() % 700L) / 700.0F : 0.0F;
      this.wavelength = Math.max(1.0F, rowHeight * 8.0F);
      int r = primary >> 16 & 0xFF;
      int g = primary >> 8 & 0xFF;
      int b = primary & 0xFF;
      if (!gradient) {
         this.low[0] = this.high[0] = r / 255.0F;
         this.low[1] = this.high[1] = g / 255.0F;
         this.low[2] = this.high[2] = b / 255.0F;
      } else {
         float[] hsb = java.awt.Color.RGBtoHSB(r, g, b, null);
         int highlight = java.awt.Color.HSBtoRGB((hsb[0] + 0.055F) % 1.0F, hsb[1] * 0.72F, Math.max(0.96F, hsb[2]));
         int[] base = new int[]{r, g, b};

         for (int i = 0; i < 3; i++) {
            this.low[i] = base[i] / 255.0F * 0.68F;
            float channel = (highlight >> 16 - i * 8 & 0xFF) / 255.0F;
            this.high[i] = channel + (1.0F - channel) * 0.2F;
         }
      }
   }

   public float phase() {
      return this.phase;
   }

   public float wavelength() {
      return this.wavelength;
   }

   public boolean isGradient() {
      return this.gradient;
   }

   public Color low(int alpha) {
      return this.color(0.0F, alpha);
   }

   public Color high(int alpha) {
      return this.color(1.0F, alpha);
   }

   public Color sample(float y, float across, int alpha) {
      if (!this.gradient) {
         return this.color(0.0F, alpha);
      }

      float position = y / this.wavelength + across * 0.33F - this.phase;
      float blend = (float)(0.5 - 0.5 * Math.cos(position * Math.PI * 2.0));
      return this.color(blend, alpha);
   }

   public Color color(float blend, int alpha) {
      return Color.of(
         this.low[0] + (this.high[0] - this.low[0]) * blend,
         this.low[1] + (this.high[1] - this.low[1]) * blend,
         this.low[2] + (this.high[2] - this.low[2]) * blend,
         Math.clamp(alpha / 255.0F, 0.0F, 1.0F) * Color.getGlobalAlpha()
      );
   }
}
