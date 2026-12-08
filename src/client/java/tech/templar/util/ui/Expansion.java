package tech.templar.util.ui;
import tech.templar.util.math.Easing;
import tech.templar.util.render.Animation;

public final class Expansion {
   public static final long OPEN_DURATION_MS = 285L;
   public static final long CLOSE_DURATION_MS = 220L;
   public final Animation animation = new Animation(285L, Easing.EASE_OUT_QUART);
   public boolean expanded;

   public void toggle() {
      this.expanded = !this.expanded;
      double distance = this.expanded ? 1.0 - this.animation.getValue() : this.animation.getValue();
      long baseDuration = this.expanded ? 285L : 220L;
      this.animation.setDuration(Math.max(85L, Math.round(baseDuration * distance)));
      this.animation.animate(this.expanded);
   }

   public void update() {
      this.animation.animate(this.expanded);
      this.animation.update();
   }
}
