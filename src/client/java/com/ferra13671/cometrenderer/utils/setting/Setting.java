package com.ferra13671.cometrenderer.utils.setting;

import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED)
public class Setting<T> {
   private T value;
   private final T defaultValue;

   public Setting(T value) {
      this.defaultValue = this.value = value;
   }

   public void toDefault() {
      this.value = this.defaultValue;
   }

   @Generated
   public T getValue() {
      return this.value;
   }

   @Generated
   public T getDefaultValue() {
      return this.defaultValue;
   }

   @Generated
   public void setValue(T value) {
      this.value = value;
   }
}
