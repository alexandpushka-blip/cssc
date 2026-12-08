package tech.templar.ui;
import tech.templar.util.text.ClientText;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ActionButton extends AbstractWidget {
   public final Runnable action;

   public ActionButton(int x, int y, Runnable action) {
      super(x, y, 16, 16, ClientText.component("Найти сервер с минимальным онлайном"));
      this.action = action;
      this.setTooltip(Tooltip.create(ClientText.component("Найти минимальный онлайн")));
   }

   public void onClick(MouseButtonEvent event, boolean doubleClick) {
      this.action.run();
   }

   public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
      int x = this.getX();
      int y = this.getY();
      boolean highlighted = this.isHoveredOrFocused();
      if (highlighted) {
         graphics.fill(x, y, x + this.width, y + this.height, 838860800);
      }

      int outline = highlighted ? -15394533 : -14538452;
      int lens = highlighted ? -8388635 : -11477820;
      int shine = highlighted ? -1 : -2555912;
      graphics.fill(x + 4, y + 2, x + 9, y + 3, outline);
      graphics.fill(x + 3, y + 3, x + 4, y + 4, outline);
      graphics.fill(x + 9, y + 3, x + 10, y + 4, outline);
      graphics.fill(x + 2, y + 4, x + 3, y + 9, outline);
      graphics.fill(x + 10, y + 4, x + 11, y + 9, outline);
      graphics.fill(x + 3, y + 9, x + 4, y + 10, outline);
      graphics.fill(x + 9, y + 9, x + 11, y + 11, outline);
      graphics.fill(x + 4, y + 10, x + 9, y + 11, outline);
      graphics.fill(x + 4, y + 4, x + 9, y + 9, lens);
      graphics.fill(x + 4, y + 4, x + 6, y + 5, shine);
      graphics.fill(x + 10, y + 10, x + 12, y + 12, outline);
      graphics.fill(x + 12, y + 12, x + 14, y + 14, outline);
      graphics.fill(x + 10, y + 10, x + 11, y + 11, lens);
   }

   public void updateWidgetNarration(NarrationElementOutput output) {
      this.defaultButtonNarrationText(output);
   }
}
