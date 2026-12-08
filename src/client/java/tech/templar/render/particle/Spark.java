package tech.templar.render.particle;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.util.Mth;

public final class Spark {
   public final long born;
   public double x;
   public double y;
   public double z;
   public double prevX;
   public double prevY;
   public double prevZ;
   public double speed;
   public final float yaw;
   public final float pitch;

   public Spark(double x, double y, double z, long now, ThreadLocalRandom random) {
      this.x = this.prevX = x;
      this.y = this.prevY = y;
      this.z = this.prevZ = z;
      this.born = now;
      this.speed = random.nextDouble() / 50.0;
      this.yaw = random.nextFloat() * 360.0F;
      this.pitch = -45.0F + random.nextFloat() * 90.0F;
   }

   public void update() {
      this.prevX = this.x;
      this.prevY = this.y;
      this.prevZ = this.z;
      float yawRad = this.yaw * (float) (Math.PI / 180.0);
      this.x = this.x + Mth.sin(yawRad) * this.speed;
      this.y = this.y + Mth.cos((this.pitch - 90.0F) * (float) (Math.PI / 180.0)) * this.speed;
      this.z = this.z + Mth.cos(yawRad) * this.speed;
      this.speed /= 1.2;
   }

   public float progress(long now) {
      return Mth.clamp((float)(now - this.born) / 600.0F, 0.0F, 1.0F);
   }

   public boolean expired(long now) {
      return now - this.born >= 600L;
   }

   public double renderX(float partialTicks) {
      return Mth.lerp(partialTicks, this.prevX, this.x);
   }

   public double renderY(float partialTicks) {
      return Mth.lerp(partialTicks, this.prevY, this.y);
   }

   public double renderZ(float partialTicks) {
      return Mth.lerp(partialTicks, this.prevZ, this.z);
   }
}
