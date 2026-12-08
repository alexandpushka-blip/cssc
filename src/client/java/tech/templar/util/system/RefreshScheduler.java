package tech.templar.util.system;

public final class RefreshScheduler {
   public long interval;
   public long nextRefresh;
   public boolean scheduled;

   public boolean advance(long now, int refreshRate, boolean enabled) {
      if (enabled && refreshRate > 0 && refreshRate <= 1000) {
         long requested = 1000000000L / refreshRate;
         if (this.scheduled && this.interval == requested) {
            long late = now - this.nextRefresh;
            if (late < 0L) {
               return false;
            }

            this.nextRefresh = now + this.interval - late % this.interval;
            return true;
         } else {
            this.interval = requested;
            this.nextRefresh = now + this.interval;
            this.scheduled = true;
            return true;
         }
      } else {
         this.scheduled = false;
         return true;
      }
   }
}
