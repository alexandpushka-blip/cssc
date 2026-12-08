package tech.templar.util.math;
import tech.templar.util.io.NetworkSample;
import tech.templar.util.render.Input;
import tech.templar.world.Path;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Motion {
   public final Vertical vertical = new Vertical();
   public int physicsState;
   public boolean verticalUnknown;
   public boolean usingItem;
   public boolean sneaking;
   public boolean sprinting;
   public double movementSpeed;
   public double groundFriction = Double.NaN;
   public net.minecraft.world.entity.player.Input groundInput;
   public int maneuverSamples;
   public int positionSamples;
   public Vec3 packetVelocity = Vec3.ZERO;
   public int packetVelocitySteps;
   public long networkTick = Long.MIN_VALUE;
   public NetworkSample networkSample = new NetworkSample(Vec3.ZERO, false);
   public Object level;
   public long originTick;
   public long lastProcessedTick = Long.MIN_VALUE;
   public Vec3 lastOrigin;
   public Vec3 currentOrigin = Vec3.ZERO;
   public Vec3 velocity = Vec3.ZERO;
   public Vec3 filteredError = Vec3.ZERO;
   public Vec3 lastObservedVelocity = Vec3.ZERO;
   public double accelerationPercent;
   public int accelerationAge = 100;
   public float lastYaw;
   public float lastPitch;
   public long viewTick;
   public double yawRate;
   public double pitchRate;
   public int angleAge = 100;
   public Vec3 forecastOrigin = Vec3.ZERO;
   public Path forecast;
   public double stability = 0.5;
   public boolean gliding;
   public int staleTicks;

   public boolean idleGround() {
      return (this.physicsState & 1) != 0 && this.staleTicks >= 4;
   }

   public double confidence() {
      if (this.maneuverSamples > 0) {
         return 0.35;
      } else if (this.idleGround()) {
         return 0.9;
      } else if (this.gliding
         || !(this.velocity.lengthSqr() < 1.0E-4)
         || !(this.filteredError.lengthSqr() < 1.0E-4)
         || this.vertical.uncertain()
         || this.verticalUnknown && this.positionSamples < 2) {
         double errorPenalty = Mth.clamp(this.filteredError.length() / (this.gliding ? 1.5 : 0.28), 0.0, 1.0) * 0.32;
         double stalePenalty = Mth.clamp(this.staleTicks * 0.05, 0.0, 0.35);
         double flightPenalty = this.gliding
            ? Mth.clamp(
               movementBps(this.velocity) * 0.002 + Math.abs(this.accelerationPercent) * 0.003 + Math.hypot(this.yawRate, this.pitchRate) * 0.004,
               0.0,
               0.3
            )
            : 0.0;
         double confidence = Mth.clamp(0.25 + this.stability * 0.75 - errorPenalty - stalePenalty - flightPenalty, 0.1, 1.0);
         return !this.vertical.uncertain()
               && (!this.verticalUnknown || this.positionSamples >= 2)
               && (this.staleTicks <= 6 || !(this.velocity.lengthSqr() >= 1.0E-4))
            ? confidence
            : Math.min(0.35, confidence);
      } else {
         return 0.95;
      }
   }

   public double driftPerTick() {
      return this.idleGround()
         ? 0.02
         : 0.02
            + this.filteredError.length()
            + (
               this.gliding
                  ? movementBps(this.velocity) * 0.0015
                     + Math.abs(this.accelerationPercent) * 0.003
                     + this.velocity.length() * Math.toRadians(Math.hypot(this.yawRate, this.pitchRate)) * 0.25
                  : 0.0
            );
   }

   private static double movementBps(net.minecraft.world.phys.Vec3 velocity) {
      return velocity.length() * 20.0;
   }
}
