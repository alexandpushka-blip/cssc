package tech.templar.util.misc;
import tech.templar.util.cache.Stable;
import tech.templar.util.world.Style;

public final class Bucket<T> {
   public final int hash;
   public final int flags;
   public final long position;
   public final long colors;
   public final int[] indices;
   public final int[] codepoints;
   public final net.minecraft.network.chat.Style[] styles;
   public final T value;
   public Bucket<T> next;
   public Stable stable;

   public Bucket(int hash, long position, long colors, int flags, int[] indices, int[] codepoints, net.minecraft.network.chat.Style[] styles, T value) {
      this.hash = hash;
      this.position = position;
      this.colors = colors;
      this.flags = flags;
      this.indices = indices;
      this.codepoints = codepoints;
      this.styles = styles;
      this.value = value;
   }
}
