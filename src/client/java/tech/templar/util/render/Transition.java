package tech.templar.util.render;

public record Transition(float from, float to, long started) {

   public float value(long now) {
      float t = Math.max(0.0F, Math.min(1.0F, (float)(now - this.started) / 2.0E8F));
      return this.from + (this.to - this.from) * t;
   }
}
