package tech.templar.util.render;

import net.minecraft.world.phys.Vec3;

public final class Strike {
   public final Vec3 spawn;
   public final Vec3 target;
   public final long spawnTime;
   public final float flightMs;
   public boolean exploded;

   public Strike(Vec3 spawn, Vec3 target, long spawnTime, float flightMs) {
      this.spawn = spawn;
      this.target = target;
      this.spawnTime = spawnTime;
      this.flightMs = flightMs;
   }
}
