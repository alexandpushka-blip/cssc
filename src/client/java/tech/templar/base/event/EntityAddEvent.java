package tech.templar.base.event;
import tech.templar.base.event.Event;
import tech.templar.world.Entity;

import lombok.Generated;

public class EntityAddEvent extends Event {
   public final net.minecraft.world.entity.Entity entity;

   @Generated
   public net.minecraft.world.entity.Entity getEntity() {
      return this.entity;
   }

   @Generated
   public EntityAddEvent(net.minecraft.world.entity.Entity entity) {
      this.entity = entity;
   }
}
