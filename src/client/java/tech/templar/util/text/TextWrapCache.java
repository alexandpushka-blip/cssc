package tech.templar.util.text;
import tech.templar.util.cache.Stable;
import tech.templar.render.FontGenerationUtil;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.FormattedCharSequence;

public final class TextWrapCache {
   public final WrappedText probe = new WrappedText();
   public final Map<WrappedText, FormattedCharSequence> entries = new LinkedHashMap<>(128, 0.75F, true);
   public long generation = FontGenerationUtil.fontGeneration();
   public boolean busy;

   public net.minecraft.network.chat.FormattedText begin(net.minecraft.network.chat.FormattedText input) {
      if (FontGenerationUtil.ENABLED && !this.busy) {
         if (this.generation != FontGenerationUtil.fontGeneration()) {
            this.entries.clear();
            this.generation = FontGenerationUtil.fontGeneration();
         }

         this.busy = true;

         try {
            this.probe.capture(input);
            return this.probe;
         } catch (RuntimeException | Error failure) {
            this.end();
            throw failure;
         }
      } else {
         return null;
      }
   }

   public FormattedCharSequence find() {
      return this.probe.cacheable() ? this.entries.get(this.probe) : null;
   }

   public FormattedCharSequence remember(FormattedCharSequence text) {
      if (this.probe.cacheable() && this.generation == FontGenerationUtil.fontGeneration()) {
         FormattedCharSequence result = Stable.snapshot(text);
         this.entries.put(this.probe.freeze(), result);
         if (this.entries.size() > 128) {
            this.entries.remove(this.entries.keySet().iterator().next());
         }

         return result;
      } else {
         return text;
      }
   }

   public void end() {
      this.probe.clear();
      this.busy = false;
   }
}
