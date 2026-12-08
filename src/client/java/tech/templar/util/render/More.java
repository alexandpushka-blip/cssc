package tech.templar.util.render;
import tech.templar.util.ui.Entry;
import tech.templar.render.FontRegistry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance.OptionInstanceSliderButton;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

public final class More extends AbstractWidget {
   public final Entry entry;
   public float hover;
   public float toggle;
   public boolean initializedAnimation;
   public boolean insideViewport;
   public int valueWidth = 50;

   public More(Entry entry) {
      super(0, 0, 100, 22, entry.label);
      this.entry = entry;
   }

   public void place(int x, int y, int width, int height, boolean visible) {
      this.setPosition(x, y);
      this.setWidth(width);
      this.setHeight(height);
      this.insideViewport = visible && !this.entry.header;
      this.visible = this.insideViewport && this.entry.delegate != null && this.entry.delegate.visible;
      this.active = !this.entry.header && this.entry.enabled.getAsBoolean();
      if (this.entry.delegate != null) {
         float scale = (float)Minecraft.getInstance().getWindow().getScreenWidth() / Math.max(1, Minecraft.getInstance().getWindow().getGuiScaledWidth());
         this.valueWidth = Math.min(
            Math.max(32, width / 3),
            Math.max(50, (int)Math.ceil(FontRegistry.sfregular(Math.max(1, Math.round(7.0F * scale))).getTextWidth(this.entry.value()) / scale) + 10)
         );
         int controlWidth = this.entry.slider()
            ? Math.min(58, Math.max(30, width / 3))
            : (this.entry.toggle() ? 23 : (this.entry.cycling() ? Math.min(92, Math.max(38, width / 2)) : width));
         int controlX = this.entry.slider() ? x + width - controlWidth - this.valueWidth : x + width - controlWidth - (this.entry.toggle() ? 4 : 0);
         this.entry.delegate.setPosition(controlX, y + 1);
         this.entry.delegate.setWidth(controlWidth);
         this.entry.delegate.setHeight(height - 2);
      }
   }

   public int valueWidth() {
      return this.valueWidth;
   }

   public void extractDelegate(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      if (this.entry.delegate != null) {
         this.entry.delegate.extractRenderState(graphics, mouseX, mouseY, delta);
         this.active = this.entry.enabled.getAsBoolean();
         this.visible = this.insideViewport && this.entry.delegate.visible;
      }
   }

   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int x, int y, float delta) {
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.visible && this.active && this.isMouseOver(event.x(), event.y())) {
         if (this.entry.cycling()
            && !this.entry.toggle()
            && event.x() >= this.entry.delegate.getX() + this.entry.delegate.getWidth() - 28
            && event.x() < this.entry.delegate.getX() + this.entry.delegate.getWidth() - 14) {
            event = new MouseButtonEvent(event.x(), event.y(), new MouseButtonInfo(event.button(), event.modifiers() | 1));
         }

         boolean handled = this.entry.delegate.mouseClicked(event, doubleClick);
         if (handled) {
            this.entry.delegate.setFocused(true);
            this.applyLivePreview();
         }

         if (handled && doubleClick && this.entry.doubleClick != null) {
            this.entry.doubleClick.run();
         }

         return handled;
      } else {
         return false;
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double x, double y) {
      boolean handled = this.active && this.entry.delegate.mouseDragged(event, x, y);
      if (handled) {
         this.applyLivePreview();
      }

      return handled;
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      return this.entry.delegate.mouseReleased(event);
   }

   public boolean keyPressed(KeyEvent event) {
      boolean handled = this.entry.delegate.keyPressed(event);
      if (handled) {
         this.applyLivePreview();
      }

      return handled;
   }

   public void applyLivePreview() {
      if (this.entry.option == Minecraft.getInstance().options.menuBackgroundBlurriness()) {
         this.flush();
      }
   }

   public boolean charTyped(CharacterEvent event) {
      return this.entry.delegate.charTyped(event);
   }

   public ComponentPath nextFocusPath(FocusNavigationEvent event) {
      return !this.entry.header && this.active && this.entry.delegate.visible && !this.isFocused() ? ComponentPath.leaf(this) : null;
   }

   public void setFocused(boolean focused) {
      super.setFocused(focused);
      if (this.entry.delegate != null) {
         this.entry.delegate.setFocused(focused);
      }
   }

   public void updateWidgetNarration(NarrationElementOutput output) {
      output.add(NarratedElementType.TITLE, this.entry.displayLabel());
      if (this.entry.delegate != null) {
         this.entry.delegate.updateNarration(output.nest());
      }
   }

   public void flush() {
      if (this.entry.delegate instanceof OptionInstanceSliderButton<?> slider) {
         slider.applyUnsavedValue();
      }
   }
}
