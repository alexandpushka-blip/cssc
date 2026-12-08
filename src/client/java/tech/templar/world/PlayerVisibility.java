package tech.templar.world;

import java.util.UUID;

public final class PlayerVisibility {
   public UUID uuid;
   public boolean visible = true;
   public double camX;
   public double camY;
   public double camZ;
   public double entityX;
   public double entityY;
   public double entityZ;
   public long nextCheck;
   public long lastSeen;
}
