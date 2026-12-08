package tech.templar.render;
import tech.templar.util.render.Passe;

import lombok.Generated;
import org.joml.Vector2f;

public class BlurConfig {
   public static final BlurConfig DEFAULT = new BlurConfig(
      new Passe[]{
         new Passe(new Vector2f(10.0F, 0.0F), 3),
         new Passe(new Vector2f(4.0F, 0.0F), 3),
         new Passe(new Vector2f(1.0F, 0.0F), 3),
         new Passe(new Vector2f(0.0F, 10.0F), 3),
         new Passe(new Vector2f(0.0F, 4.0F), 3),
         new Passe(new Vector2f(0.0F, 1.0F), 3)
      }
   );
   /** Small separable blur used when the reduced-resolution HUD pyramid is unavailable. */
   public static final BlurConfig HUD_FALLBACK = new BlurConfig(
      new Passe[]{new Passe(new Vector2f(4.0F, 0.0F), 2), new Passe(new Vector2f(0.0F, 4.0F), 2)}
   );
   public final Passe[] passes;

   @Generated
   public BlurConfig(Passe[] passes) {
      this.passes = passes;
   }
}
