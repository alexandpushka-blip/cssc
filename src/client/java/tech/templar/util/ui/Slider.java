package tech.templar.util.ui;
import tech.templar.util.world.Options;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import tech.templar.base.mixins.SettingsCycleAccessor;
import tech.templar.base.mixins.SettingsWidgetAccessor;

public final class Slider extends AbstractSliderButton {
   public final CycleButton<Object> original;
   public final SettingsCycleAccessor access;
   public final Component caption;

   public Slider(CycleButton<?> original, Component caption) {
      super(0, 0, 58, 20, original.getMessage(), 0.0);
      this.original = (CycleButton<Object>)original;
      this.access = (SettingsCycleAccessor)original;
      this.caption = caption;
      this.sync();
   }

   public List<Object> values() {
      return this.access.templar$values().getDefaultList();
   }

   public void sync() {
      List<Object> values = this.values();
      this.value = (double)Math.max(0, values.indexOf(this.original.getValue())) / Math.max(1, values.size() - 1);
      this.active = this.original.active;
      this.visible = this.original.visible;
      this.setTooltip(((SettingsWidgetAccessor)this.original).templar$tooltip().get());
      this.updateMessage();
   }

   public void updateMessage() {
      this.setMessage(net.minecraft.client.Options.genericValueLabel(this.caption, this.access.templar$stringifier().apply(this.original.getValue())));
   }

   public void applyValue() {
      List<Object> values = this.values();
      if (!values.isEmpty()) {
         this.select(values.get(Math.clamp((int)Math.round(this.value * (values.size() - 1)), 0, values.size() - 1)));
      }
   }

   public void select(Object selected) {
      if (!selected.equals(this.original.getValue())) {
         this.original.setValue(selected);
         this.access.templar$onValueChange().onValueChange(this.original, selected);
      }

      this.sync();
   }

   public boolean keyPressed(KeyEvent event) {
      if (this.active && this.canChangeValue && (event.isLeft() || event.isRight())) {
         List<Object> values = this.values();
         if (values.isEmpty()) {
            return false;
         }

         int index = Math.max(0, values.indexOf(this.original.getValue()));
         this.select(values.get(Math.clamp(index + (event.isLeft() ? -1 : 1), 0, values.size() - 1)));
         return true;
      } else {
         return super.keyPressed(event);
      }
   }

   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int x, int y, float delta) {
      this.sync();
      super.extractWidgetRenderState(graphics, x, y, delta);
   }

   public String formattedValue() {
      return this.original.getValue() instanceof Number number && number.intValue() > 0
         ? number.intValue() + "x"
         : this.access.templar$stringifier().apply(this.original.getValue()).getString();
   }

   public double numericValue() {
      return ((Number)this.original.getValue()).doubleValue();
   }

   public void setNumericValue(double number) {
      Object selected = this.values()
         .stream()
         .filter(value -> value instanceof Number candidate && candidate.doubleValue() == number)
         .findFirst()
         .orElseThrow(IllegalArgumentException::new);
      this.select(selected);
   }
}
