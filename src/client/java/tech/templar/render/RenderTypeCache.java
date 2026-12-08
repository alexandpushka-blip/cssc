package tech.templar.render;

import java.util.LinkedHashMap;
import java.util.Map;

public final class RenderTypeCache<K, V> {
   public static final int MAX_PER_VARIANT = 128;
   public final Map<K, V> enabled = new LinkedHashMap<>(128, 0.75F, true);
   public final Map<K, V> disabled = new LinkedHashMap<>(128, 0.75F, true);
   public Object owner;
   public long generation = FontGenerationUtil.fontGeneration();

   public Map<K, V> prepare(Object currentOwner, boolean variant) {
      long current = FontGenerationUtil.fontGeneration();
      if (this.owner != currentOwner || this.generation != current) {
         this.enabled.clear();
         this.disabled.clear();
         this.owner = currentOwner;
         this.generation = current;
      }

      return variant ? this.enabled : this.disabled;
   }

   public V find(Object owner, K key, boolean variant) {
      return FontGenerationUtil.ENABLED ? this.prepare(owner, variant).get(key) : null;
   }

   public void remember(Object owner, K key, boolean variant, V value) {
      if (FontGenerationUtil.ENABLED && value != null) {
         Map<K, V> entries = this.prepare(owner, variant);
         entries.put(key, value);
         if (entries.size() > 128) {
            entries.remove(entries.keySet().iterator().next());
         }
      }
   }
}
