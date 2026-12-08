package tech.templar.base.setting;

import java.util.LinkedList;
import java.util.function.BooleanSupplier;
import lombok.Generated;

public class ColorMode extends Setting<String> {
   public final LinkedList<Value> values = new LinkedList<>();

   public ColorMode(String name) {
      super(name);
   }

   public ColorMode values(String... values) {
      for (String value : values) {
         this.values.add(new Value(value));
      }

      return this;
   }

   public boolean is(String value) {
      return this.getValue().equalsIgnoreCase(value);
   }

   public ColorMode defaultValue(String value) {
      this.setValue(value);
      return this;
   }

   public ColorMode exclusion() {
      super.exclusion();
      return this;
   }

   public ColorMode setVisible(BooleanSupplier visible) {
      this.visible = visible;
      return this;
   }

   public ColorMode copy() {
      ColorMode copy = new ColorMode(this.getName());
      String[] copiedValues = new String[this.values.size()];
      int index = 0;

      for (Value value : this.values) {
         copiedValues[index++] = value.getValue();
      }

      copy.values(copiedValues);
      copy.defaultValue(this.getValue());

      for (int i = 0; i < this.values.size(); i++) {
         Bind source = this.values.get(i).getBind();
         Bind target = copy.values.get(i).getBind();
         target.setKey(source.getKey());
         target.setActionType(source.getActionType());
      }

      return copy;
   }

   @Generated
   public LinkedList<Value> getValues() {
      return this.values;
   }
}
