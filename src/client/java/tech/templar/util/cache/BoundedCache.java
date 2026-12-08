package tech.templar.util.cache;
import tech.templar.util.ui.Entry;

import java.util.LinkedHashMap;

public final class BoundedCache<K, V> extends LinkedHashMap<K, V> {
   public BoundedCache() {
      super(64, 0.75F, true);
   }

   @Override
   public boolean removeEldestEntry(java.util.Map.Entry<K, V> eldest) {
      return this.size() > 256;
   }
}
