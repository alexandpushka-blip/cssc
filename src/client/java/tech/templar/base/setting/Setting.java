package tech.templar.base.setting;
import tech.templar.base.module.Module;
import tech.templar.util.cache.VisibilityToggle;

import java.util.function.BooleanSupplier;
import lombok.Generated;

public abstract class Setting<T> implements VisibilityToggle {
   public final String name;
   public T value;
   public String icon;
   public Module module;
   public boolean cloned;
   public boolean excludedFromStackCopy;
   public BooleanSupplier visible = () -> true;

   public abstract Setting<T> copy();

   public Setting(String name) {
      this.name = name;
   }

   public Setting(String name, String icon) {
      this.name = name;
      this.icon = icon;
   }

   @Override
   public Setting<?> setVisible(BooleanSupplier visible) {
      this.visible = visible;
      return this;
   }

   public boolean isVisible() {
      return this.visible.getAsBoolean();
   }

   public Setting<T> exclusion() {
      this.excludedFromStackCopy = true;
      return this;
   }

   public String getDisplayName() {
      return tech.templar.util.text.ClientText.label(this.name);
   }

   @Generated
   public String getName() {
      return this.name;
   }

   @Generated
   public T getValue() {
      return this.value;
   }

   @Generated
   public String getIcon() {
      return this.icon;
   }

   @Generated
   public Module getModule() {
      return this.module;
   }

   @Generated
   public boolean isCloned() {
      return this.cloned;
   }

   @Generated
   public boolean isExcludedFromStackCopy() {
      return this.excludedFromStackCopy;
   }

   @Generated
   public BooleanSupplier getVisible() {
      return this.visible;
   }

   @Generated
   public void setValue(T value) {
      if (!java.util.Objects.equals(this.value, value)) {
         tech.templar.config.ConfigManager.markDirty();
      }

      this.value = value;
   }

   @Generated
   public void setModule(Module module) {
      this.module = module;
   }

   @Generated
   public void setCloned(boolean cloned) {
      this.cloned = cloned;
   }
}
