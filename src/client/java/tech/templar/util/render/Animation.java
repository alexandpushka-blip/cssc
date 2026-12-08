package tech.templar.util.render;
import tech.templar.util.math.Easing;

import lombok.Generated;

public class Animation {
   public double value;
   public double startValue;
   public double target;
   public long duration;
   public Easing easing;
   public long startTime;
   public boolean finished = true;

   public Animation(long duration, Easing easing) {
      this.duration = duration;
      this.easing = easing;
      this.value = 0.0;
      this.target = 0.0;
      this.startValue = 0.0;
   }

   public Animation(long duration) {
      this(duration, Easing.EASE_OUT_EXPO);
   }

   public void animate(double target) {
      if (this.target != target) {
         this.startValue = this.value;
         this.target = target;
         this.startTime = System.currentTimeMillis();
         this.finished = false;
      }
   }

   public void animate(boolean target) {
      double targetValue = 0.0;
      if (target) {
         targetValue = 1.0;
      }

      if (this.target != targetValue) {
         this.startValue = this.value;
         this.target = targetValue;
         this.startTime = System.currentTimeMillis();
         this.finished = false;
      }
   }

   public void update() {
      if (!this.finished) {
         long timeAlive = System.currentTimeMillis() - this.startTime;
         double progress = Math.min(1.0, (double)timeAlive / this.duration);
         if (progress >= 1.0) {
            this.value = this.target;
            this.finished = true;
         } else {
            double eased = this.easing.apply(progress);
            this.value = this.startValue + (this.target - this.startValue) * eased;
         }
      }
   }

   public void setValue(double value) {
      this.value = value;
      this.startValue = value;
      this.target = value;
      this.finished = true;
   }

   public void setDuration(long duration) {
      this.duration = duration;
   }

   public long getDuration() {
      return this.duration;
   }

   public void setEasing(Easing easing) {
      this.easing = easing;
   }

   public double getValue() {
      return this.value;
   }

   public boolean isFinished() {
      return this.finished;
   }

   @Generated
   public void setStartValue(double startValue) {
      this.startValue = startValue;
   }

   @Generated
   public double getTarget() {
      return this.target;
   }

   @Generated
   public void setTarget(double target) {
      this.target = target;
   }
}
