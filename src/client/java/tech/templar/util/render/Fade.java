package tech.templar.util.render;
import tech.templar.util.ui.Entry;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

public final class Fade {
   public static final long DURATION_NANOS = 200000000L;
   public final Long2ObjectOpenHashMap<Transition> transitions = new Long2ObjectOpenHashMap();
   public LongSet target = LongSets.EMPTY_SET;

   public boolean retarget(LongSet next, long now) {
      if (this.target.equals(next)) {
         return false;
      }

      LongIterator longIterator = this.target.iterator();

      while (longIterator.hasNext()) {
         long key = (Long)longIterator.next();
         if (!next.contains(key)) {
            this.change(key, 1.0F, now);
         }
      }

      longIterator = next.iterator();

      while (longIterator.hasNext()) {
         long key = (Long)longIterator.next();
         if (!this.target.contains(key)) {
            this.change(key, 0.15F, now);
         }
      }

      this.target = LongSets.unmodifiable(new LongOpenHashSet(next));
      return true;
   }

   public void change(long key, float to, long now) {
      float current = this.opacity(key, now);
      this.transitions.put(key, new Transition(current, to, now));
   }

   public float opacity(long key, long now) {
      Transition transition = (Transition)this.transitions.get(key);
      return transition == null ? 1.0F : transition.value(now);
   }

   public boolean advance(long now) {
      boolean removed = false;
      ObjectIterator<it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry<Transition>> iterator = this.transitions.long2ObjectEntrySet().fastIterator();

      while (iterator.hasNext()) {
         Transition transition = (Transition)((it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry)iterator.next()).getValue();
         if (transition.to() == 1.0F && now - transition.started() >= 200000000L) {
            iterator.remove();
            removed = true;
         }
      }

      return removed;
   }

   public LongSet retained() {
      return new LongOpenHashSet(this.transitions.keySet());
   }

   public Long2ObjectMap<Transition> transitions() {
      return this.transitions;
   }

   public void reset() {
      this.transitions.clear();
      this.target = LongSets.EMPTY_SET;
   }
}
