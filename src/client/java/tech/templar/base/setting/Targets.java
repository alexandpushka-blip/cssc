package tech.templar.base.setting;

import java.util.LinkedList;
import java.util.List;
import java.util.function.BooleanSupplier;
import lombok.Generated;

public class Targets extends Setting<List<Glow>> {
   public final LinkedList<Glow> values = new LinkedList<>();

   public Targets(String name) {
      super(name);
   }

   public Targets values(Glow... values) {
      this.values.addAll(List.of(values));
      return this;
   }

   public boolean isEnabled(String value) {
      for (Glow setting : this.values) {
         if (setting.getName().equalsIgnoreCase(value) && setting.getValue()) {
            return true;
         }
      }

      return false;
   }

   public Targets exclusion() {
      super.exclusion();
      return this;
   }

   public Targets setVisible(BooleanSupplier visible) {
      this.visible = visible;
      return this;
   }

   public Targets copy() {
      Targets copy = new Targets(this.getName());

      for (Glow setting : this.values) {
         copy.values(setting.copy());
      }

      return copy;
   }

   @Generated
   public LinkedList<Glow> getValues() {
      return this.values;
   }
}
