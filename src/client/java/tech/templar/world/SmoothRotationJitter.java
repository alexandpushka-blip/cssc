package tech.templar.world;

import java.util.Random;

/** Slow angular drift with continuous velocity and acceleration between random samples. */
public final class SmoothRotationJitter {
   private final Random random = new Random();
   private long lastUpdateNanos;
   private double phase;
   private double fade;
   private double orbitPhase;
   private double yawAmplitude;
   private double pitchAmplitude;
   private double frequency;
   private double yawFrom;
   private double yawTo;
   private double pitchFrom;
   private double pitchTo;
   private double wavePhase;
   private double yawNoise;
   private double pitchNoise;

   public Rotation apply(Rotation rotation, boolean enabled, float yawStrength, float pitchStrength,
                         float speed, float smoothness) {
      return this.apply(rotation, enabled, yawStrength, pitchStrength, speed, smoothness, "Шум");
   }

   public Rotation apply(Rotation rotation, boolean enabled, float yawStrength, float pitchStrength,
                         float speed, float smoothness, String pattern) {
      long now = System.nanoTime();
      if (this.lastUpdateNanos == 0L) {
         this.lastUpdateNanos = now;
         this.yawTo = this.random.nextDouble(-1.0, 1.0);
         this.pitchTo = this.random.nextDouble(-1.0, 1.0);
         return rotation;
      }

      // Integrate a phase instead of multiplying absolute time by a slider value.
      // Changing speed or resuming after a stall cannot jump to another noise sample.
      double seconds = Math.clamp((now - this.lastUpdateNanos) / 1_000_000_000.0, 0.0, 0.1);
      this.lastUpdateNanos = now;
      double softness = bounded(smoothness, 0.2F, 2.0F, 1.0F);
      double response = -Math.expm1(-seconds / (softness * 0.35));
      this.yawAmplitude += (bounded(yawStrength, 0.0F, 3.0F, 0.0F) - this.yawAmplitude) * response;
      this.pitchAmplitude += (bounded(pitchStrength, 0.0F, 3.0F, 0.0F) - this.pitchAmplitude) * response;
      this.frequency += (bounded(speed, 0.1F, 2.0F, 0.65F) - this.frequency) * response;
      this.fade = enabled ? Math.min(1.0, this.fade + seconds / softness)
         : Math.max(0.0, this.fade - seconds / softness);

       this.phase += seconds * this.frequency;
       this.wavePhase += seconds * this.frequency * Math.PI * 2.0;
       this.orbitPhase += seconds * this.frequency * 2.0;
      while (this.phase >= 1.0) {
         this.phase -= 1.0;
         this.yawFrom = this.yawTo;
         this.pitchFrom = this.pitchTo;
         this.yawTo = this.random.nextDouble(-1.0, 1.0);
         this.pitchTo = this.random.nextDouble(-1.0, 1.0);
      }

      // Quintic interpolation has zero first and second derivatives at both ends.
      double blend = smootherstep(this.phase);
      double envelope = smootherstep(this.fade);
      double noiseYaw = this.yawFrom + (this.yawTo - this.yawFrom) * blend;
      double noisePitch = this.pitchFrom + (this.pitchTo - this.pitchFrom) * blend;
       double waveYaw = Math.sin(this.wavePhase);
       double wavePitch = Math.sin(this.wavePhase * 0.83 + Math.PI / 3.0);
       double secondaryWave = Math.sin(this.wavePhase * 1.91 + Math.PI / 5.0);
       double desiredYaw = switch (pattern) {
          case "Волна" -> waveYaw;
          case "Смешанный" -> waveYaw * 0.65 + noiseYaw * 0.35;
          case "Эллипс", "Орбита" -> Math.cos(this.wavePhase);
          case "Пульс" -> Math.sin(this.wavePhase) * Math.abs(Math.sin(this.wavePhase * 0.5));
          case "Двойная волна" -> waveYaw * 0.64 + secondaryWave * 0.36;
          default -> noiseYaw;
       };
       double desiredPitch = switch (pattern) {
          case "Волна" -> wavePitch;
          case "Смешанный" -> wavePitch * 0.65 + noisePitch * 0.35;
          case "Эллипс" -> Math.sin(this.wavePhase * 0.73 + Math.PI / 2.0) * 0.72;
          case "Пульс" -> Math.cos(this.wavePhase) * Math.abs(Math.sin(this.wavePhase * 0.5)) * 0.7;
          case "Двойная волна" -> wavePitch * 0.64 + Math.sin(this.wavePhase * 1.57 + Math.PI / 3.0) * 0.36;
          case "Орбита" -> Math.sin(this.wavePhase);
          default -> noisePitch;
       };
       if ("Орбита".equals(pattern)) {
          desiredYaw *= 0.72 + 0.28 * Math.sin(this.orbitPhase * 2.0);
          desiredPitch *= 0.72 + 0.28 * Math.cos(this.orbitPhase * 1.7);
       }
      double noiseResponse = -Math.expm1(-seconds / (softness * 0.06));
      this.yawNoise += (desiredYaw - this.yawNoise) * noiseResponse;
      this.pitchNoise += (desiredPitch - this.pitchNoise) * noiseResponse;
      double yaw = this.yawNoise * this.yawAmplitude * envelope;
      double pitch = this.pitchNoise * this.pitchAmplitude * envelope;
      return new Rotation(rotation.getYaw() + (float)yaw,
         Math.clamp(rotation.getPitch() + (float)pitch, -90.0F, 90.0F));
   }

   public void reset() {
      this.lastUpdateNanos = 0L;
       this.phase = 0.0;
       this.fade = 0.0;
       this.orbitPhase = 0.0;
      this.yawAmplitude = 0.0;
      this.pitchAmplitude = 0.0;
      this.frequency = 0.0;
      this.yawFrom = 0.0;
      this.pitchFrom = 0.0;
      this.yawTo = 0.0;
      this.pitchTo = 0.0;
      this.wavePhase = this.yawNoise = this.pitchNoise = 0.0;
   }

   private static double smootherstep(double value) {
      return value * value * value * (value * (value * 6.0 - 15.0) + 10.0);
   }

   private static float bounded(float value, float minimum, float maximum, float fallback) {
      return Float.isFinite(value) ? Math.clamp(value, minimum, maximum) : fallback;
   }
}
