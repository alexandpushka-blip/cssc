package tech.templar.base.event;
import tech.templar.base.event.Event;

import lombok.Generated;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class Travel extends Event {
   public final LivingEntity entity;
   public Vec3 oldVelocity;

   @Generated
   public LivingEntity getEntity() {
      return this.entity;
   }

   @Generated
   public Vec3 getOldVelocity() {
      return this.oldVelocity;
   }

   @Generated
   public void setOldVelocity(Vec3 oldVelocity) {
      this.oldVelocity = oldVelocity;
   }

   @Generated
   public Travel(LivingEntity entity, Vec3 oldVelocity) {
      this.entity = entity;
      this.oldVelocity = oldVelocity;
   }
}
