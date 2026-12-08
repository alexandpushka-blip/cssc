package tech.templar.render;

/** Shared damage pulse for every Target ESP style, including its fade after losing the crosshair. */
public final class TargetHitFeedback {
   public static final int HIT_COLOR = 0xFFFF2828;
   private Object target;
   private int previousHurtTime;
   private float previousHealth;
   private long hitAt;
   private boolean flashing;

   public float update(Object target, int hurtTime, float health, long now) {
      if (target != this.target) {
         this.reset();
         this.target = target;
         this.previousHealth = health;
      }
      if (target == null) return 0.0F;
      if (hurtTime > this.previousHurtTime || health < this.previousHealth - 0.001F) {
         this.hitAt = now;
         this.flashing = true;
      }
      this.previousHurtTime = hurtTime;
      this.previousHealth = health;
      float pulse = 0.0F;
      if (this.flashing) {
         float progress = Math.clamp((now - this.hitAt - 100_000_000L) / 400_000_000.0F, 0.0F, 1.0F);
         pulse = 1.0F - progress * progress * (3.0F - 2.0F * progress);
         if (progress >= 1.0F) this.flashing = false;
      }
      return Math.max(pulse, Math.clamp(hurtTime / 10.0F, 0.0F, 1.0F));
   }

   public void reset() {
      this.target = null;
      this.previousHurtTime = 0;
      this.previousHealth = 0.0F;
      this.flashing = false;
      this.hitAt = 0L;
   }

   public static int tint(int color, float strength) {
      strength = Math.clamp(strength, 0.0F, 1.0F);
      int red = (int)((color >> 16 & 255) + ((HIT_COLOR >> 16 & 255) - (color >> 16 & 255)) * strength);
      int green = (int)((color >> 8 & 255) + ((HIT_COLOR >> 8 & 255) - (color >> 8 & 255)) * strength);
      int blue = (int)((color & 255) + ((HIT_COLOR & 255) - (color & 255)) * strength);
      return color & 0xFF000000 | red << 16 | green << 8 | blue;
   }
}
