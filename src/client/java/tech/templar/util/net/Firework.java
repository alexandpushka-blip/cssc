package tech.templar.util.net;
import tech.templar.base.event.Event;

import lombok.Generated;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class Firework extends Event {
   public final LivingEntity boostedEntity;
   public final Vec3 oldVelocity;
   public Vec3 velocity;

   public Firework(LivingEntity boostedEntity, Vec3 oldVelocity, Vec3 velocity) {
      this.boostedEntity = boostedEntity;
      this.oldVelocity = oldVelocity;
      this.velocity = velocity;
   }

   @Generated
   public LivingEntity getBoostedEntity() {
      return this.boostedEntity;
   }

   @Generated
   public Vec3 getOldVelocity() {
      return this.oldVelocity;
   }

   @Generated
   public Vec3 getVelocity() {
      return this.velocity;
   }

   @Generated
   public void setVelocity(Vec3 velocity) {
      this.velocity = velocity;
   }
}
