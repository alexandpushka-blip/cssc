package tech.templar.render;
import tech.templar.util.math.Weights;

import java.util.Objects;

public record Material(
   String name,
   Weights baseColor,
   float metallic,
   float roughness,
   Weights emissive,
   float alphaCutoff,
   String alphaMode,
   boolean doubleSided,
   int baseColorTexture,
   int metallicRoughnessTexture,
   int normalTexture,
   int occlusionTexture,
   int emissiveTexture
) {

   public Material {
      name = Objects.requireNonNull(name, "name");
      Objects.requireNonNull(baseColor, "baseColor");
      Objects.requireNonNull(emissive, "emissive");
      alphaMode = Objects.requireNonNull(alphaMode, "alphaMode");
   }
}
