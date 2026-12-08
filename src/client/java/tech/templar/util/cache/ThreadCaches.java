package tech.templar.util.cache;
import tech.templar.render.FontGenerationUtil;

import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.Arrays;
import net.minecraft.client.gui.render.TextureSetup;

public final class ThreadCaches {
   public static final ThreadLocal<ThreadCaches> CACHES = ThreadLocal.withInitial(ThreadCaches::new);
   public final TextureSetup[] entries = new TextureSetup[32];
   public long generation = FontGenerationUtil.fontGeneration();
   public int cursor;
   public int recent;

   public static ThreadCaches current() {
      return CACHES.get();
   }

   public TextureSetup find(GpuTextureView t0, GpuTextureView t1, GpuTextureView t2, GpuSampler s0, GpuSampler s1, GpuSampler s2) {
      long current = FontGenerationUtil.fontGeneration();
      if (this.generation != current) {
         Arrays.fill(this.entries, null);
         this.generation = current;
      }

      TextureSetup hit = this.entries[this.recent];
      if (matches(hit, t0, t1, t2, s0, s1, s2)) {
         return hit;
      }

      for (int i = 0; i < this.entries.length; i++) {
         if (i != this.recent && matches(this.entries[i], t0, t1, t2, s0, s1, s2)) {
            this.recent = i;
            return this.entries[i];
         }
      }

      return null;
   }

   public void remember(TextureSetup setup) {
      this.entries[this.cursor] = setup;
      this.recent = this.cursor;
      this.cursor = (this.cursor + 1) % this.entries.length;
   }

   public static boolean matches(TextureSetup setup, GpuTextureView t0, GpuTextureView t1, GpuTextureView t2, GpuSampler s0, GpuSampler s1, GpuSampler s2) {
      return setup != null
         && setup.texure0() == t0
         && setup.texure1() == t1
         && setup.texure2() == t2
         && setup.sampler0() == s0
         && setup.sampler1() == s1
         && setup.sampler2() == s2;
   }
}
