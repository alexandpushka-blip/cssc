package tech.templar.render.ambience.autumn;

/** Immutable snapshot shared by the autumn simulation and render hooks. */
public record AutumnSettings(boolean overrideWeather, float intensity, float windStrength, float windDirection,
                             boolean dynamicWind, float haze, AutumnPalette.Style palette, float lifetime,
                             int maxParticles, float volume, boolean canopyMuffling) {
   public static final AutumnSettings DEFAULT = new AutumnSettings(true, 1.0F, 0.8F, 0.0F, true,
      0.35F, AutumnPalette.Style.MIXED, 10.0F, 2000, 0.7F, true);
}
