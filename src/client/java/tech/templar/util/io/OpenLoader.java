package tech.templar.util.io;
import tech.templar.util.math.Easing;
import tech.templar.util.render.Animation;
import tech.templar.base.setting.Setting;

import java.util.function.BooleanSupplier;
import lombok.Generated;

public class OpenLoader extends Setting<Boolean> {
   public final Animation clickAnimation = new Animation(220L, Easing.EASE_OUT_QUART);
   public String label;
   public Runnable action;
   public boolean pressed;

   public OpenLoader(String name) {
      super(name);
      this.setValue(false);
      this.label = name;
   }

   public OpenLoader label(String label) {
      this.label = label;
      return this;
   }

   public OpenLoader action(Runnable action) {
      this.action = action;
      return this;
   }

   public void press() {
      this.pressed = true;
      this.clickAnimation.setValue(0.0);
      if (this.action != null) {
         this.action.run();
      }
   }

   public boolean consumePress() {
      if (this.pressed) {
         this.pressed = false;
         return true;
      } else {
         return false;
      }
   }

   public OpenLoader setVisible(BooleanSupplier visible) {
      this.visible = visible;
      return this;
   }

   public OpenLoader exclusion() {
      super.exclusion();
      return this;
   }

   public OpenLoader copy() {
      return new OpenLoader(this.getName()).label(this.label).action(this.action);
   }

   @Generated
   public Animation getClickAnimation() {
      return this.clickAnimation;
   }

   @Generated
   public String getLabel() {
      return this.label;
   }

   @Generated
   public Runnable getAction() {
      return this.action;
   }

   @Generated
   public boolean isPressed() {
      return this.pressed;
   }
}
