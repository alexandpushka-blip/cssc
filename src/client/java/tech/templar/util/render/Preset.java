package tech.templar.util.render;
import tech.templar.render.core.Color;

import java.util.concurrent.ThreadLocalRandom;

public record Preset(int primary, int secondary, int shadow) {

   public static Preset create(ThreadLocalRandom random) {
      float primaryHue = random.nextFloat();
      float secondaryHue = (primaryHue + random.nextFloat(0.08F, 0.19F)) % 1.0F;
      int primary = java.awt.Color.HSBtoRGB(primaryHue, random.nextFloat(0.58F, 0.86F), random.nextFloat(0.88F, 1.0F));
      int secondary = java.awt.Color.HSBtoRGB(secondaryHue, random.nextFloat(0.48F, 0.76F), random.nextFloat(0.78F, 0.95F));
      int shadow = java.awt.Color.HSBtoRGB(primaryHue, random.nextFloat(0.3F, 0.62F), random.nextFloat(0.05F, 0.14F));
      return new Preset(primary, secondary, shadow);
   }
}
