package tech.templar.base.setting;
import tech.templar.render.CustomColor;

import java.util.function.BooleanSupplier;

public final class GlowColor extends CustomColor {
   public final boolean supportsAlpha;

   public GlowColor(String name, boolean supportsAlpha, int value) {
      super(name);
      this.supportsAlpha = supportsAlpha;
      this.defaultValue(value);
   }

   public void setValue(Integer value) {
      super.setValue(this.supportsAlpha ? value : value | 0xFF000000);
   }

   public boolean supportsAlpha() {
      return this.supportsAlpha;
   }

   public GlowColor visibleWhen(BooleanSupplier visible) {
      this.setVisible(visible);
      return this;
   }
}
