package tech.templar.util.render;
import tech.templar.util.world.Options;

import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public record AfterimageProgress(
   double x,
   double y,
   double z,
   float age,
   int seed,
   float scale,
   int rgb,
   Identifier texture,
   boolean emissive,
   Options options,
   float effectTime,
   float riseHeight,
   long born
) {

   public float progress(long now) {
      return Mth.clamp((float)(now - this.born) / (this.options.explosionSeconds() * 1.0E9F), 0.0F, 1.0F);
   }
}
