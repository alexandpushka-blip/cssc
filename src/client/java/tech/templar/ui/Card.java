package tech.templar.ui;
import tech.templar.util.math.Easing;
import tech.templar.util.render.Animation;

public final class Card {
   public final Animation presence = new Animation(180L, Easing.EASE_OUT_QUAD);
   public final Animation content = new Animation(260L, Easing.EASE_OUT_QUAD);
   public final Animation width = new Animation(220L, Easing.EASE_OUT_EXPO);
   public final Animation position = new Animation(220L, Easing.EASE_OUT_QUAD);
   public ItemCardEntry current;
   public ItemCardEntry previous;
   public boolean positioned;

   public void update(ItemCardEntry entry) {
      this.presence.animate(entry != null);
      this.presence.update();
      if (entry != null) {
         if (this.current == null) {
            this.content.setValue(1.0);
         } else if (this.current.stack().getItem() != entry.stack().getItem() || !this.current.key().equals(entry.key())) {
            this.previous = this.current;
            this.content.setValue(0.0);
            this.content.animate(1.0);
         }

         this.current = entry;
      }

      this.content.update();
      if (this.content.isFinished()) {
         this.previous = null;
      }
   }

   public void reset() {
      this.presence.setValue(0.0);
      this.content.setValue(1.0);
      this.current = null;
      this.previous = null;
      this.positioned = false;
   }
}
