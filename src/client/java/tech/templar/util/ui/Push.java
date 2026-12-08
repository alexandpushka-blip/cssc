package tech.templar.util.ui;

public final class Push {
   public float from;
   public float target;
   public long started;
   public long duration;
   public boolean initialized;

   public float value(long now) {
      if (this.duration <= 0L) {
         return this.target;
      }

      float time = Math.clamp((float)(now - this.started) / (float)this.duration, 0.0F, 1.0F);
      float remaining = 1.0F - time;
      return this.target + (this.from - this.target) * remaining * remaining * remaining;
   }

   public void moveTo(float target, long now, long duration) {
      if (!this.initialized) {
         this.snap(target);
      } else if (this.target != target) {
         this.from = this.value(now);
         this.target = target;
         this.started = now;
         this.duration = Math.max(1L, duration);
      }
   }

   public void snap(float value) {
      this.initialized = true;
      this.from = this.target = value;
      this.duration = 0L;
   }

   public boolean settled(long now) {
      return this.duration <= 0L || now - this.started >= this.duration;
   }
}
