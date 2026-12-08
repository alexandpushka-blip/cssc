package tech.templar.util.math;

public final class Vertical {
   public static final double DRAG = 0.98F;
   public static final double LEVITATION_DRAG = 0.7840000152587892;
   public static final double LEVITATION_ACCELERATION = 0.009800000190734863;
   public static final double SAMPLE_TOLERANCE = 0.0015;
   public static final double MODEL_ADVANTAGE = 5.0E-4;
   public double previousMean;
   public int previousTicks;
   public int pendingLevel;
   public int confirmations;
   public int level;
   public boolean uncertain;

   public void reset() {
      this.previousMean = 0.0;
      this.previousTicks = 0;
      this.pendingLevel = 0;
      this.confirmations = 0;
      this.level = 0;
      this.uncertain = false;
   }

   public void observe(double displacement, int ticks, double gravity) {
      if (Double.isFinite(displacement) && Double.isFinite(gravity) && ticks >= 1 && ticks <= 16) {
         double mean = displacement / ticks;
         if (this.previousTicks > 0) {
            double weight = transitionWeight(this.previousTicks, ticks, 0.7840000152587892);
            double equilibrium = (mean - weight * this.previousMean) / (1.0 - weight);
            int candidate = (int)Math.round(equilibrium * 0.21599998474121085 / 0.009800000190734863);
            double levitationError = Math.abs(
               mean - nextMean(this.previousMean, this.previousTicks, ticks, 0.7840000152587892, 0.009800000190734863 * candidate)
            );
            double gravityError = Math.abs(mean - nextMean(this.previousMean, this.previousTicks, ticks, 0.98F, -gravity * 0.98F));
            double slowFallError = Math.abs(mean - nextMean(this.previousMean, this.previousTicks, ticks, 0.98F, -Math.min(gravity, 0.01) * 0.98F));
            boolean fits = candidate >= 1 && candidate <= 256 && levitationError <= 0.0015 && levitationError + 5.0E-4 < Math.min(gravityError, slowFallError);
            if (fits) {
               this.confirmations = candidate == this.pendingLevel ? Math.min(3, this.confirmations + 1) : 1;
               this.pendingLevel = candidate;
               this.level = this.confirmations >= 2 ? candidate : 0;
            } else {
               this.pendingLevel = 0;
               this.confirmations = 0;
               this.level = 0;
            }

            this.uncertain = this.level == 0 && Math.min(gravityError, slowFallError) > 0.0015;
         }

         this.previousMean = mean;
         this.previousTicks = ticks;
      } else {
         this.reset();
      }
   }

   public int level() {
      return this.level;
   }

   public boolean uncertain() {
      return this.uncertain;
   }

   public static double endpointVelocity(double displacement, int ticks, double drag, double acceleration) {
      double sum = geometricSum(drag, ticks);
      double equilibrium = acceleration / (1.0 - drag);
      return equilibrium + Math.pow(drag, ticks) * (displacement - ticks * equilibrium) / sum;
   }

   public static double nextMean(double mean, int priorTicks, int ticks, double drag, double acceleration) {
      double weight = transitionWeight(priorTicks, ticks, drag);
      return weight * mean + (1.0 - weight) * acceleration / (1.0 - drag);
   }

   public static double transitionWeight(int priorTicks, int ticks, double drag) {
      return Math.pow(drag, priorTicks) * geometricSum(drag, ticks) / ticks / (geometricSum(drag, priorTicks) / priorTicks);
   }

   public static double geometricSum(double drag, int ticks) {
      return (1.0 - Math.pow(drag, ticks)) / (1.0 - drag);
   }

   public static boolean effectActive(int duration, int elapsedTicks) {
      return duration == -1 || duration > elapsedTicks;
   }
}
