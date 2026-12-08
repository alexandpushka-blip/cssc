package tech.templar.ui;
import tech.templar.render.BlurAware;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public abstract class TemplarScreen extends net.minecraft.client.gui.screens.Screen implements BlurAware {
   public static final String LOGO_GLYPH = String.valueOf('\ue900');

   public TemplarScreen(Component title) {
      super(title);
   }

   public abstract void renderTemplar(float value, float localValue);

   public void extractRenderState(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float delta) {
   }

   public void extractBackground(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float delta) {
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }
}
