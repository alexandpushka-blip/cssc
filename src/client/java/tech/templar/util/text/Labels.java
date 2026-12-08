package tech.templar.util.text;
import tech.templar.render.core.Color;
import tech.templar.render.Font;
import tech.templar.render.FontGenerationUtil;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;

public final class Labels {
   public final WrappedText probe = new WrappedText();
   public final Map<WrappedText, Label> entries = new LinkedHashMap<>(128, 0.75F, true);
   public Font currentFont;
   public int alphaBits = Float.floatToIntBits(1.0F);
   public long generation = FontGenerationUtil.fontGeneration();
   public boolean busy;

   public Label prepare(Component component, Font font) {
      if (FontGenerationUtil.ENABLED && !this.busy) {
         long currentGeneration = FontGenerationUtil.fontGeneration();
         int currentAlpha = Float.floatToIntBits(Color.getGlobalAlpha());
         if (this.currentFont != font || this.generation != currentGeneration || this.alphaBits != currentAlpha) {
            this.clear();
            this.currentFont = font;
            this.generation = currentGeneration;
            this.alphaBits = currentAlpha;
         }

         this.busy = true;

         try {
            this.probe.capture(component);
            if (!this.probe.cacheable()) {
               return prepareFresh(this.probe, font);
            }

            Label hit = this.entries.get(this.probe);
            if (hit != null) {
               return hit;
            }

            Label label = prepareFresh(this.probe, font);
            if (this.generation == FontGenerationUtil.fontGeneration()) {
               this.entries.put(this.probe.freeze(), label);
               if (this.entries.size() > 128) {
                  this.entries.remove(this.entries.keySet().iterator().next());
               }
            }

            return label;
         } finally {
            this.probe.clear();
            this.busy = false;
         }
      } else {
         return prepareFresh(component, font);
      }
   }

   public static Label prepareFresh(net.minecraft.network.chat.FormattedText source, Font font) {
      FormattedText text = new FormattedText(source);
      return new Label(text, font.getTextWidth(source.getString()), font.getTextWidth(text));
   }

   public void clear() {
      this.entries.clear();
   }
}
