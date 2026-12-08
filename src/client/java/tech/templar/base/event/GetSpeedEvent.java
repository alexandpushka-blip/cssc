package tech.templar.base.event;
import tech.templar.base.event.Event;

import lombok.Generated;
import net.minecraft.world.phys.Vec3;

public class GetSpeedEvent extends Event {
   public final float speed;
   public final Vec3 vec3;

   @Generated
   public float getSpeed() {
      return this.speed;
   }

   @Generated
   public Vec3 getVec3() {
      return this.vec3;
   }

   @Generated
   public GetSpeedEvent(float speed, Vec3 vec3) {
      this.speed = speed;
      this.vec3 = vec3;
   }
}
