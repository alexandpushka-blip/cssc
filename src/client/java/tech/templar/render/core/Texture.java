package tech.templar.render.core;
import tech.templar.util.render.Sampler;

import java.util.Objects;

public record Texture(String name, int image, Sampler sampler) {

   public Texture {
      name = Objects.requireNonNull(name, "name");
      if (image < 0) {
         throw new IllegalArgumentException("Invalid texture image");
      }

      Objects.requireNonNull(sampler, "sampler");
   }
}
