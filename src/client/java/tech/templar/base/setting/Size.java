package tech.templar.base.setting;
import tech.templar.util.math.Easing;
import tech.templar.util.render.Animation;

import java.util.function.BooleanSupplier;
import lombok.Generated;

public class Size extends Setting<Float> {
   public static final long MIDDLE_CLICK_CHAIN_MS = 600L;
   public float min;
   public float max;
   public float increment;
   public float bindValue;
   public Float bindRestoreValue;
   public int bindRestoreKey = -1;
   public Float defaultValue;
   public Float middleRestoreValue;
   public long lastMiddleClickTime;
   public Runnable runnable;
   public final Bind bind = new Bind(-1, ActionType.TOGGLE);
   public final Animation dragAnim = new Animation(250L, Easing.EASE_OUT_BACK);
   public final Animation popAnimation = new Animation(250L, Easing.EASE_OUT_BACK);

   public Size(String name) {
      super(name);
   }

   public Size mmi(float min, float max, float increment) {
      this.min = min;
      this.max = max;
      this.increment = increment;
      this.bindValue = this.normalize(this.bindValue);
      return this;
   }

   public Size mmi(double min, double max, double increment) {
      this.min = (float)min;
      this.max = (float)max;
      this.increment = (float)increment;
      this.bindValue = this.normalize(this.bindValue);
      return this;
   }

   public Size defaultValue(float value) {
      this.defaultValue = value;
      this.setValue(value);
      this.bindValue = value;
      return this;
   }

   public void handleValueMiddleClick(long now) {
      boolean secondClick = this.middleRestoreValue != null && now - this.lastMiddleClickTime <= 600L;
      if (secondClick) {
         this.setValue(this.normalize(this.middleRestoreValue));
         this.middleRestoreValue = null;
         this.lastMiddleClickTime = 0L;
      } else {
         this.middleRestoreValue = this.getValue();
         this.lastMiddleClickTime = now;
         this.setValue(this.normalize(this.defaultValue == null ? this.getValue() : this.defaultValue));
      }
   }

   public void setBindValue(float value) {
      this.bindValue = this.normalize(value);
      this.bindRestoreValue = null;
   }

   public void setValue(Float value) {
      super.setValue(value);
      this.bindRestoreValue = null;
   }

   public void toggleBindValue() {
      if (this.bindRestoreValue != null && this.bindRestoreKey == this.bind.getKey()) {
         this.setValue(this.bindRestoreValue);
      } else {
         this.bindRestoreValue = this.getValue();
         this.bindRestoreKey = this.bind.getKey();
         super.setValue(this.normalize(this.bindValue));
      }
   }

   public float normalize(float value) {
      float normalized = Math.clamp(value, this.min, this.max);
      if (this.increment > 0.0F) {
         normalized = Math.round(normalized / this.increment) * this.increment;
         normalized = Math.clamp(normalized, this.min, this.max);
      }

      return normalized;
   }

   public Size runnable(Runnable runnable) {
      this.runnable = runnable;
      return this;
   }

   public Size exclusion() {
      super.exclusion();
      return this;
   }

   public Size setVisible(BooleanSupplier visible) {
      this.visible = visible;
      return this;
   }

   public Size copy() {
      Size copy = new Size(this.getName())
         .mmi(this.min, this.max, this.increment)
         .defaultValue(this.defaultValue == null ? this.getValue() : this.defaultValue);
      copy.setValue(this.getValue());
      copy.setBindValue(this.bindValue);
      copy.getBind().setKey(this.bind.getKey());
      copy.getBind().setActionType(this.bind.getActionType());
      return copy;
   }

   @Generated
   public float getMin() {
      return this.min;
   }

   @Generated
   public float getMax() {
      return this.max;
   }

   @Generated
   public float getIncrement() {
      return this.increment;
   }

   @Generated
   public float getBindValue() {
      return this.bindValue;
   }

   @Generated
   public Float getDefaultValue() {
      return this.defaultValue;
   }

   @Generated
   public Float getMiddleRestoreValue() {
      return this.middleRestoreValue;
   }

   @Generated
   public long getLastMiddleClickTime() {
      return this.lastMiddleClickTime;
   }

   @Generated
   public Runnable getRunnable() {
      return this.runnable;
   }

   @Generated
   public Bind getBind() {
      return this.bind;
   }

   @Generated
   public Animation getDragAnim() {
      return this.dragAnim;
   }

   @Generated
   public Animation getPopAnimation() {
      return this.popAnimation;
   }
}
