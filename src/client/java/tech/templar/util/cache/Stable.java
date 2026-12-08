package tech.templar.util.cache;
import tech.templar.util.system.Probe;
import tech.templar.util.world.Style;

import java.util.Arrays;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;

public final class Stable implements FormattedCharSequence {
   public final int[] indices;
   public final int[] codepoints;
   public final net.minecraft.network.chat.Style[] styles;
   public final int hash;
   public final boolean obfuscated;

   public Stable(Probe probe) {
      this.indices = Arrays.copyOf(probe.indices, probe.length);
      this.codepoints = Arrays.copyOf(probe.codepoints, probe.length);
      this.styles = Arrays.copyOf(probe.styles, probe.length);
      this.hash = probe.hash;
      this.obfuscated = probe.obfuscated;
   }

   public static FormattedCharSequence snapshot(FormattedCharSequence text) {
      if (text instanceof Stable) {
         return text;
      }

      Probe probe = new Probe();
      probe.capture(text);
      return probe.length <= 512 ? new Stable(probe) : text;
   }

   public boolean accept(FormattedCharSink sink) {
      for (int i = 0; i < this.styles.length; i++) {
         if (!sink.accept(this.indices[i], this.styles[i], this.codepoints[i])) {
            return false;
         }
      }

      return true;
   }
}
