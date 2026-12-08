package tech.templar.render;
import tech.templar.base.setting.Setting;

import java.util.function.BooleanSupplier;

public class CustomColor extends Setting<Integer> {
   public CustomColor(String name) {
      super(name);
   }

   public CustomColor defaultValue(int color) {
      this.setValue(color);
      return this;
   }

   public CustomColor exclusion() {
      super.exclusion();
      return this;
   }

   public CustomColor setVisible(BooleanSupplier visible) {
      this.visible = visible;
      return this;
   }

   public CustomColor copy() {
      return new CustomColor(this.getName()).defaultValue(this.getValue());
   }
}
