package tech.templar.util.render;
import tech.templar.render.particle.ParticleScene;

public record Parameters(float duration, float spread, float twist, float rise, float fragmentSize, float glow, boolean trails) {

   public Parameters {
      duration = ParticleScene.finiteClamp(duration, 2.5F, 6.0F, 4.5F);
      spread = ParticleScene.finiteClamp(spread, 0.5F, 2.5F, 1.5F);
      twist = ParticleScene.finiteClamp(twist, 0.5F, 2.5F, 1.0F);
      rise = ParticleScene.finiteClamp(rise, 0.5F, 3.0F, 1.5F);
      fragmentSize = ParticleScene.finiteClamp(fragmentSize, 0.12F, 0.35F, 0.22F);
      glow = ParticleScene.finiteClamp(glow, 0.25F, 1.5F, 0.8F);
   }
}
