package tech.templar.util.ui;

import lombok.Generated;

public class Hover {
   public double value;
   public double velocity;
   public double target;
   public double stiffness;
   public double damping;
   public long lastNanos = -1L;

   public Hover() {
      this(190.0, 24.0);
   }

   public Hover(double stiffness, double damping) {
      this.stiffness = stiffness;
      this.damping = damping;
   }

   public Hover set(double target) {
      this.target = target;
      return this;
   }

   public Hover set(boolean target) {
      this.target = target ? 1.0 : 0.0;
      return this;
   }

   public Hover stiffness(double stiffness) {
      this.stiffness = stiffness;
      return this;
   }

   public Hover damping(double damping) {
      this.damping = damping;
      return this;
   }

   public void update() {
      long now = System.nanoTime();
      if (this.lastNanos < 0L) {
         this.lastNanos = now;
      } else {
         double dt = (now - this.lastNanos) / 1.0E9;
         this.lastNanos = now;
         if (!(dt <= 0.0)) {
            if (dt > 0.05) {
               dt = 0.05;
            }

            int steps = (int)Math.ceil(dt / 0.004166666666666667);
            double sub = dt / steps;

            for (int i = 0; i < steps; i++) {
               double accel = this.stiffness * (this.target - this.value) - this.damping * this.velocity;
               this.velocity += accel * sub;
               this.value = this.value + this.velocity * sub;
            }
         }
      }
   }

   public void snap(double value) {
      this.value = value;
      this.target = value;
      this.velocity = 0.0;
      this.lastNanos = -1L;
   }

   public float floatValue() {
      return (float)this.value;
   }

   public boolean isSettled() {
      return Math.abs(this.target - this.value) < 0.001 && Math.abs(this.velocity) < 0.001;
   }

   @Generated
   public double getValue() {
      return this.value;
   }

   @Generated
   public double getVelocity() {
      return this.velocity;
   }

   @Generated
   public double getTarget() {
      return this.target;
   }
}
