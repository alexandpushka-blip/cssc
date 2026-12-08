package tech.templar.util.render;
import tech.templar.base.setting.Size;

import java.util.function.BooleanSupplier;

public final class Quality extends Size {
   public Quality(String name, float value, float min, float max) {
      super(name);
      this.mmi(min, max, 0.1F);
      this.defaultValue(value);
   }

   public Quality setStep(float step) {
      this.mmi(this.getMin(), this.getMax(), step);
      return this;
   }

   public Quality visibleWhen(BooleanSupplier visible) {
      this.setVisible(visible);
      return this;
   }
}
