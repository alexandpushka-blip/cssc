package tech.templar.base.setting;
import tech.templar.util.math.Easing;
import tech.templar.util.render.Animation;

import java.util.function.BooleanSupplier;
import lombok.Generated;

public class Glow extends Setting<Boolean> {
   public final Bind bind = new Bind(-1, ActionType.TOGGLE);
   public final Animation animation = new Animation(300L, Easing.EASE_OUT_QUART);

   public Glow(String name) {
      super(name);
      this.setValue(false);
   }

   public Glow(String name, String icon) {
      super(name, icon);
      this.setValue(false);
   }

   public Glow defaultValue(boolean value) {
      this.setValue(value);
      return this;
   }

   public Glow exclusion() {
      super.exclusion();
      return this;
   }

   public Glow setVisible(BooleanSupplier visible) {
      this.visible = visible;
      return this;
   }

   public Glow copy() {
      Glow copy = new Glow(this.getName()).defaultValue(this.getValue());
      copy.getBind().setKey(this.bind.getKey());
      copy.getBind().setActionType(this.bind.getActionType());
      return copy;
   }

   @Generated
   public Bind getBind() {
      return this.bind;
   }

   @Generated
   public Animation getAnimation() {
      return this.animation;
   }
}
