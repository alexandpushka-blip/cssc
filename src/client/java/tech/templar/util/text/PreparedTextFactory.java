package tech.templar.util.text;
import tech.templar.util.cache.Stable;
import tech.templar.util.system.Probe;
import tech.templar.render.Font;
import tech.templar.render.FontGenerationUtil;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.Font.PreparedText;
import net.minecraft.util.FormattedCharSequence;

public final class PreparedTextFactory {
   public static PreparedText prepare(
      TextLayoutCache<PreparedText> cache,
      net.minecraft.client.gui.Font font,
      FormattedCharSequence text,
      float x,
      float y,
      int color,
      boolean shadow,
      boolean includeEmpty,
      int background,
      Operation<PreparedText> original
   ) {
      if (FontGenerationUtil.ENABLED && font.getClass() == net.minecraft.client.gui.Font.class && Float.isFinite(x) && Float.isFinite(y)) {
         long position = (long)Float.floatToIntBits(x) << 32 | Float.floatToIntBits(y) & 4294967295L;
         long colors = (long)color << 32 | background & 4294967295L;
         int flags = (shadow ? 1 : 0) | (includeEmpty ? 2 : 0);
         Stable stable = text instanceof Stable snapshot ? snapshot : null;
         if (stable != null) {
            PreparedText hit = cache.findStable(stable, position, colors, flags);
            if (hit != null) {
               return hit;
            }
         }

         Probe probe = cache.begin();
         if (probe == null) {
            return (PreparedText)original.call(new Object[]{font, text, x, y, color, shadow, includeEmpty, background});
         }

         try {
            probe.capture(text);
            PreparedText hit = cache.find(position, colors, flags, stable);
            if (hit != null) {
               return hit;
            }

            PreparedText result = (PreparedText)original.call(new Object[]{font, probe, x, y, color, shadow, includeEmpty, background});
            cache.remember(position, colors, flags, result, stable);
            return result;
         } finally {
            cache.end();
         }
      } else {
         return (PreparedText)original.call(new Object[]{font, text, x, y, color, shadow, includeEmpty, background});
      }
   }
}
