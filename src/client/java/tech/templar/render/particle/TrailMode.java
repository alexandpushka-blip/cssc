package tech.templar.render.particle;
import tech.templar.base.setting.ColorMode;
import tech.templar.util.misc.Option;

import java.util.Arrays;
import java.util.function.BooleanSupplier;

public final class TrailMode extends ColorMode {
   public TrailMode(String name, Option... options) {
      super(name);
      this.values(Arrays.stream(options).map(Option::value).distinct().toArray(String[]::new));
      this.defaultValue(options[0].value());
   }

   public TrailMode visibleWhen(BooleanSupplier visible) {
      this.setVisible(visible);
      return this;
   }
}
