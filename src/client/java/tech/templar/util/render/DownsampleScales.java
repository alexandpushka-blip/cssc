package tech.templar.util.render;

public final class DownsampleScales {
   public static final float[] SCALES = new float[]{0.33333334F, 0.5F, 0.75F, 1.0F};
   public int tier = 1;
   public long lowSince;
   public long highSince;
   public long changedAt;

   public float scale(String mode, float fps, float target, long now) {
      if ("Авто".equals(mode)) {
         if (Float.isFinite(fps) && !(fps <= 0.0F) && Float.isFinite(target) && !(target <= 0.0F)) {
            if (fps < target * 0.92F) {
               this.highSince = 0L;
               if (this.lowSince == 0L) {
                  this.lowSince = now;
               }

               if (now - this.lowSince >= 1500000000L && now - this.changedAt >= 2000000000L && this.tier > 0) {
                  this.tier--;
                  this.changedAt = now;
                  this.lowSince = now;
               }
            } else if (fps > target * 1.28F) {
               this.lowSince = 0L;
               if (this.highSince == 0L) {
                  this.highSince = now;
               }

               if (now - this.highSince >= 4500000000L && now - this.changedAt >= 4500000000L && this.tier < 3) {
                  this.tier++;
                  this.changedAt = now;
                  this.highSince = now;
               }
            } else {
               this.lowSince = this.highSince = 0L;
            }

            return SCALES[this.tier];
         } else {
            return SCALES[this.tier];
         }
      } else {
         this.lowSince = this.highSince = 0L;
         String text = mode;
         byte data = -1;
         switch (text.hashCode()) {
            case 50629:
               if (text.equals("33%")) {
                  data = 2;
               }
               break;
            case 54535:
               if (text.equals("75%")) {
                  boolean flag = true;
                  return 0.75F;
               }
               break;
            case 1507412:
               if (text.equals("100%")) {
                  boolean localFlag = false;
                  return 1.0F;
               }
         }

         switch (data) {
            case 0:
               return 1.0F;
            case 1:
               return 0.75F;
            case 2:
               return 0.33333334F;
            default:
               return 0.5F;
         }
      }
   }

   public void reset() {
      this.tier = 1;
      this.lowSince = this.highSince = this.changedAt = 0L;
   }
}
