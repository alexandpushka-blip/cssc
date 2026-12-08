package tech.templar.util.player;
import tech.templar.base.setting.Bind;
import tech.templar.base.setting.Setting;

import java.util.function.BooleanSupplier;

public class SwapKey extends Setting<Bind> {
   public SwapKey(String name) {
      super(name);
   }

   public SwapKey defaultValue(Bind bind) {
      this.setValue(bind);
      return this;
   }

   public SwapKey exclusion() {
      super.exclusion();
      return this;
   }

   public SwapKey setVisible(BooleanSupplier visible) {
      this.visible = visible;
      return this;
   }

   public SwapKey copy() {
      return new SwapKey(this.getName()).defaultValue(new Bind(this.getValue().getKey(), this.getValue().getActionType()));
   }
}
