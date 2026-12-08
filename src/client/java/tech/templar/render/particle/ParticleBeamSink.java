package tech.templar.render.particle;
import tech.templar.render.RenderGlowingUtil;

public final class ParticleBeamSink implements BeamParticleSink, ParticleSink {
   @Override
   public void point(double x, double y, double z, float size, int color) {
      RenderGlowingUtil.glowPoint(x, y, z, size, color);
   }

   @Override
   public void beam(double ax, double ay, double az, double bx, double by, double bz, float width, int color) {
      RenderGlowingUtil.glowBeam(ax, ay, az, bx, by, bz, width, color);
   }
}
