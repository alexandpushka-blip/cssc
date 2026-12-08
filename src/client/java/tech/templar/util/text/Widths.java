package tech.templar.util.text;
import tech.templar.render.FontGenerationUtil;

import it.unimi.dsi.fastutil.objects.Object2FloatLinkedOpenHashMap;

public final class Widths {
   public static final int MAX_ENTRIES = 1024;
   public static final int MAX_LENGTH = 256;
   public final Object2FloatLinkedOpenHashMap<String> widths = new Object2FloatLinkedOpenHashMap();
   public long generation = FontGenerationUtil.fontGeneration();

   public Widths() {
      this.widths.defaultReturnValue(Float.NaN);
   }

   public float get(String text) {
      if (!cacheable(text)) {
         return Float.NaN;
      }

      long current = FontGenerationUtil.fontGeneration();
      if (this.generation != current) {
         this.widths.clear();
         this.generation = current;
      }

      return this.widths.getAndMoveToFirst(text);
   }

   public void put(String text, float width) {
      if (cacheable(text) && Float.isFinite(width)) {
         this.widths.putAndMoveToFirst(text, width);
         if (this.widths.size() > 1024) {
            this.widths.removeLastFloat();
         }
      }
   }

   public static boolean cacheable(String text) {
      return FontGenerationUtil.ENABLED && text != null && text.length() <= 256;
   }
}
