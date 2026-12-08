package tech.templar.util.ui;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.OptionInstance.OptionInstanceSliderButton;
import net.minecraft.client.OptionInstance.SliderableValueSet;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import tech.templar.base.mixins.SettingsCycleAccessor;
import tech.templar.base.mixins.SettingsOptionAccessor;
import tech.templar.base.mixins.SettingsSliderAccessor;

public final class Entry {
   public final Component label;
   public final AbstractWidget delegate;
   public final OptionInstance<?> option;
   public final String section;
   public String icon = "";
   public String english = "";
   public BooleanSupplier enabled;
   public BooleanSupplier selected = () -> false;
   public Runnable doubleClick;
   public DoubleSupplier numericValue;
   public DoubleConsumer numericSetter;
   public final boolean header;

   public Entry(Component label, AbstractWidget delegate, OptionInstance<?> option, String section) {
      this.label = label;
      this.delegate = delegate;
      this.option = option;
      this.section = section;
      this.header = delegate == null;
      this.enabled = () -> delegate != null && delegate.active;
   }

   public static Entry from(AbstractWidget widget, OptionInstance<?> option, String section) {
      Component label = option != null
         ? ((SettingsOptionAccessor)(Object)option).templar$caption()
         : (widget instanceof CycleButton ? ((SettingsCycleAccessor)widget).templar$name() : widget.getMessage());
      if (option == Minecraft.getInstance().options.guiScale() && widget instanceof CycleButton<?> cycle) {
         widget = new Slider(cycle, label);
      }

      return new Entry(label, widget, option, section);
   }

   public String key() {
      return this.label.getContents() instanceof TranslatableContents contents ? contents.getKey() : this.label.getString();
   }

   public boolean matches(String query) {
      return (this.displayLabel().getString() + " " + this.english + " " + this.key()).toLowerCase(Locale.ROOT).contains(query);
   }

   public Component displayLabel() {
      return this.delegate != null && this.option == null && !this.slider() && !this.cycling() ? this.delegate.getMessage() : this.label;
   }

   public boolean slider() {
      return this.delegate instanceof AbstractSliderButton;
   }

   public boolean toggle() {
      return this.delegate instanceof CycleButton<?> cycle
         && cycle.getValue() instanceof Boolean
         && this.option != Minecraft.getInstance().options.enableVsync();
   }

   public boolean cycling() {
      return this.delegate instanceof CycleButton;
   }

   public boolean isOn() {
      return this.delegate instanceof CycleButton<?> cycle && Boolean.TRUE.equals(cycle.getValue());
   }

   public double fraction() {
      return this.delegate instanceof AbstractSliderButton slider ? ((SettingsSliderAccessor)slider).templar$value() : 0.0;
   }

   public boolean editableNumber() {
      return this.slider()
         && (
            this.numericValue != null
               || this.delegate instanceof Slider
               || this.option != null
                  && this.option.values() instanceof SliderableValueSet<?> values
                  && values.fromSliderValue(this.fraction()) instanceof Number
         );
   }

   public double numericScale() {
      return this.value().strip().endsWith("%") ? 100.0 : 1.0;
   }

   public String numberText() {
      double number = this.numericValue != null
         ? this.numericValue.getAsDouble()
         : (
            this.delegate instanceof Slider slider
               ? slider.numericValue()
               : ((Number)((SliderableValueSet)this.option.values()).fromSliderValue(this.fraction())).doubleValue() * this.numericScale()
         );
      return BigDecimal.valueOf(number).stripTrailingZeros().toPlainString();
   }

   public void setNumber(double number) {
      if (!Double.isFinite(number)) {
         throw new IllegalArgumentException();
      }

      if (this.numericSetter != null) {
         this.numericSetter.accept(number);
      } else if (this.delegate instanceof Slider slider) {
         slider.setNumericValue(number);
      } else {
         SliderableValueSet values = (SliderableValueSet)this.option.values();
         Number current = (Number)values.fromSliderValue(this.fraction());
         double raw = number / this.numericScale();
         Object requested;
         if (current instanceof Integer) {
            if (raw != Math.rint(raw) || raw < -2.1474836E9F || raw > 2.147483647E9) {
               throw new IllegalArgumentException();
            }

            requested = (int)raw;
         } else if (current instanceof Long) {
            requested = (long)raw;
         } else if (current instanceof Float) {
            requested = (float)raw;
         } else {
            requested = raw;
         }

         Optional<?> validated = values.validateValue(requested);
         Object valid = validated.orElseThrow(IllegalArgumentException::new);
         ((SettingsSliderAccessor)this.delegate).templar$setFraction(values.toSliderValue(valid));
         if (this.delegate instanceof OptionInstanceSliderButton<?> slider) {
            slider.applyUnsavedValue();
         }
      }
   }

   public String value() {
      if (this.delegate == null) {
         return "";
      } else if (this.delegate instanceof Slider slider) {
         return slider.formattedValue();
      } else if (this.option == Minecraft.getInstance().options.fov()) {
         return String.valueOf(this.option.get());
      } else if (this.option == Minecraft.getInstance().options.gamma() && this.option.get() instanceof Number number) {
         return Math.round(number.doubleValue() * 100.0) + "%";
      } else if (this.delegate instanceof CycleButton<?> cycle) {
         return ((SettingsCycleAccessor)cycle).templar$stringifier().apply(cycle.getValue()).getString();
      } else {
         String text = this.delegate.getMessage().getString();
         String name = this.label.getString();
         if (text.startsWith(name)) {
            text = text.substring(name.length());
         }

         return text.replaceFirst("^[:：\\s]+", "");
      }
   }
}
