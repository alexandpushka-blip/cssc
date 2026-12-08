package tech.templar.util.cache;

import java.util.IdentityHashMap;
import java.util.WeakHashMap;

public final class TickCache<V> {
   public static final WeakHashMap<TickCache<?>, Boolean> LIVE = new WeakHashMap<>();
   public final IdentityHashMap<Object, V> entries = new IdentityHashMap<>();
   public final int capacity;
   public Object world;
   public long tick;

   public TickCache(int capacity) {
      if (capacity <= 0) {
         throw new IllegalArgumentException("capacity");
      }

      this.capacity = capacity;
      LIVE.put(this, Boolean.TRUE);
   }

   public V find(Object world, long tick, Object key) {
      this.scope(world, tick);
      return this.entries.get(key);
   }

   public void remember(Object world, long tick, Object key, V value) {
      this.scope(world, tick);
      if (this.entries.size() >= this.capacity && !this.entries.containsKey(key)) {
         this.entries.clear();
      }

      this.entries.put(key, value);
   }

   public void scope(Object world, long tick) {
      if (this.world != world || this.tick != tick) {
         this.entries.clear();
         this.world = world;
         this.tick = tick;
      }
   }

   public void clear() {
      this.entries.clear();
      this.world = null;
   }

   public static void clearAll() {
      for (TickCache<?> cache : LIVE.keySet()) {
         cache.clear();
      }
   }
}
