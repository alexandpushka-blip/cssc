package tech.templar.world;

import net.minecraft.resources.Identifier;

public final class SpawnedPlayer {
   public final double x;
   public final double y;
   public final double z;
   public final float yaw;
   public final float phase;
   public final Identifier skin;
   public final boolean slim;
   public final long born;

   public SpawnedPlayer(double x, double y, double z, float yaw, float phase, Identifier skin, boolean slim, long born) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.yaw = yaw;
      this.phase = phase;
      this.skin = skin;
      this.slim = slim;
      this.born = born;
   }
}
