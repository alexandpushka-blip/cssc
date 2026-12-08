package tech.templar.base.event;
import tech.templar.base.event.Event;

import lombok.Generated;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class EntityTravelEvent extends Event {
   public final LivingEntity entity;
   public final Vec3 input;

   @Generated
   public LivingEntity getEntity() {
      return this.entity;
   }

   @Generated
   public Vec3 getInput() {
      return this.input;
   }

   @Generated
   public EntityTravelEvent(LivingEntity entity, Vec3 input) {
      this.entity = entity;
      this.input = input;
   }
}
