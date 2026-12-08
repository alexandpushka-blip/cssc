package tech.templar.base.setting;
import tech.templar.util.math.Easing;
import tech.templar.util.render.Animation;

import lombok.Generated;

public class Value {
   public final String value;
   public final Animation animation = new Animation(300L, Easing.EASE_OUT_QUART);
   public final Bind bind = new Bind(-1, ActionType.TOGGLE);

   public String getDisplayName() {
      return tech.templar.util.text.ClientText.label(this.value);
   }

   @Generated
   public String getValue() {
      return this.value;
   }

   @Generated
   public Animation getAnimation() {
      return this.animation;
   }

   @Generated
   public Bind getBind() {
      return this.bind;
   }

   @Generated
   public Value(String value) {
      this.value = value;
   }
}
