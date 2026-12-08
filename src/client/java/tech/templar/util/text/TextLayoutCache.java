package tech.templar.util.text;
import tech.templar.util.cache.Stable;
import tech.templar.util.misc.Bucket;
import tech.templar.util.system.Probe;
import tech.templar.render.FontGenerationUtil;

import java.util.Arrays;

public final class TextLayoutCache<T> {
   public static final int MAX_ENTRIES = 128;
   public static final int MAX_CODEPOINTS = 512;
   public final Bucket<T>[] entries;
   public final Bucket<T>[] buckets;
   public final Probe probe = new Probe();
   public long generation = FontGenerationUtil.fontGeneration();
   public int next;
   public boolean busy;

   public TextLayoutCache() {
      this.entries = new Bucket[128];
      this.buckets = new Bucket[256];
   }

   public Probe begin() {
      if (FontGenerationUtil.ENABLED && !this.busy) {
         this.refresh();
         this.busy = true;
         return this.probe;
      } else {
         return null;
      }
   }

   public void refresh() {
      long current = FontGenerationUtil.fontGeneration();
      if (this.generation != current) {
         Arrays.fill(this.entries, null);
         Arrays.fill(this.buckets, null);
         this.next = 0;
         this.generation = current;
      }
   }

   public T findStable(Stable text, long position, long colors, int flags) {
      if (FontGenerationUtil.ENABLED && !this.busy && !text.obfuscated) {
         this.refresh();

         for (Bucket<T> entry = this.buckets[this.bucket(text.hash, position, colors, flags)]; entry != null; entry = entry.next) {
            if (entry.stable == text && entry.position == position && entry.colors == colors && entry.flags == flags) {
               return entry.value;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public void end() {
      this.probe.clear();
      this.busy = false;
   }

   public T find(long position, long colors, int flags) {
      return this.find(position, colors, flags, null);
   }

   public T find(long position, long colors, int flags, Stable stable) {
      if (!this.probe.obfuscated && this.probe.length <= 512) {
         for (Bucket<T> entry = this.buckets[this.bucket(this.probe.hash, position, colors, flags)]; entry != null; entry = entry.next) {
            if (entry.hash == this.probe.hash
               && entry.position == position
               && entry.colors == colors
               && entry.flags == flags
               && entry.styles.length == this.probe.length) {
               boolean equal = true;

               for (int i = 0; i < this.probe.length; i++) {
                  if (entry.indices[i] != this.probe.indices[i]
                     || entry.codepoints[i] != this.probe.codepoints[i]
                     || !entry.styles[i].equals(this.probe.styles[i])) {
                     equal = false;
                     break;
                  }
               }

               if (equal) {
                  if (stable != null) {
                     entry.stable = stable;
                  }

                  return entry.value;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public void remember(long position, long colors, int flags, T value) {
      this.remember(position, colors, flags, value, null);
   }

   public void remember(long position, long colors, int flags, T value, Stable stable) {
      if (value != null && !this.probe.obfuscated && this.probe.length <= 512 && this.generation == FontGenerationUtil.fontGeneration()) {
         Bucket<T> evicted = this.entries[this.next];
         if (evicted != null) {
            int oldBucket = this.bucket(evicted.hash, evicted.position, evicted.colors, evicted.flags);
            if (this.buckets[oldBucket] == evicted) {
               this.buckets[oldBucket] = evicted.next;
            } else {
               for (Bucket<T> previous = this.buckets[oldBucket]; previous != null; previous = previous.next) {
                  if (previous.next == evicted) {
                     previous.next = evicted.next;
                     break;
                  }
               }
            }
         }

         int newBucket = this.bucket(this.probe.hash, position, colors, flags);
         Bucket<T> entry = new Bucket<>(
            this.probe.hash,
            position,
            colors,
            flags,
            Arrays.copyOf(this.probe.indices, this.probe.length),
            Arrays.copyOf(this.probe.codepoints, this.probe.length),
            Arrays.copyOf(this.probe.styles, this.probe.length),
            value
         );
         entry.stable = stable;
         entry.next = this.buckets[newBucket];
         this.buckets[newBucket] = this.entries[this.next] = entry;
         this.next = (this.next + 1) % 128;
      }
   }

   public int bucket(int hash, long position, long colors, int flags) {
      int mixed = 31 * (31 * (31 * hash + Long.hashCode(position)) + Long.hashCode(colors)) + flags;
      return (mixed ^ mixed >>> 16) & this.buckets.length - 1;
   }
}
