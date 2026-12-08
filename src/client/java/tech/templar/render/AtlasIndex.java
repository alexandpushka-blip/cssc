package tech.templar.render;

import java.util.Objects;

public final class AtlasIndex<T> {
   public static final int MAX_ENTRIES = 1024;
   public final Object[] keys = new Object[1024];
   public final Object[] values = new Object[1024];
   public final int[] hashes = new int[1024];
   public final int[] links = new int[1024];
   public final int[] slots = new int[1024];
   public final int[] heads = new int[2048];
   public int size;

   public int index(Object key, int hash, int slot) {
      for (int index = this.heads[slot] - 1; index >= 0; index = this.links[index] - 1) {
         if (this.hashes[index] == hash && Objects.equals(key, this.keys[index])) {
            return index;
         }
      }

      return -1;
   }

   public T find(Object key) {
      int hash = Objects.hashCode(key);
      int slot = (hash ^ hash >>> 16) & this.heads.length - 1;
      int index = this.index(key, hash, slot);
      return (T)(index < 0 ? null : this.values[index]);
   }

   public void remember(Object key, T value) {
      if (value != null && this.size != 1024) {
         int hash = Objects.hashCode(key);
         int slot = (hash ^ hash >>> 16) & this.heads.length - 1;
         int index = this.index(key, hash, slot);
         if (index >= 0) {
            this.values[index] = value;
         } else {
            this.keys[this.size] = key;
            this.values[this.size] = value;
            this.hashes[this.size] = hash;
            this.slots[this.size] = slot;
            this.links[this.size] = this.heads[slot];
            this.heads[slot] = ++this.size;
         }
      }
   }

   public void clear() {
      for (int i = 0; i < this.size; i++) {
         this.keys[i] = this.values[i] = null;
         this.heads[this.slots[i]] = 0;
      }

      this.size = 0;
   }
}
