package tech.templar.util.render;
import tech.templar.base.setting.Glow;

import java.util.function.BooleanSupplier;

public final class Stars extends Glow {
   public Stars(String name, boolean value) {
      super(name);
      this.defaultValue(value);
   }

   public Stars visibleWhen(BooleanSupplier visible) {
      this.setVisible(visible);
      return this;
   }
}
