package tech.templar.base.event;
import tech.templar.base.event.Event;
import tech.templar.world.Entity;

public class EntityMoveRelativeEvent extends Event {
   public final net.minecraft.world.entity.Entity entity;

   public EntityMoveRelativeEvent(net.minecraft.world.entity.Entity entity) {
      this.entity = entity;
   }

   public net.minecraft.world.entity.Entity getEntity() {
      return this.entity;
   }
}
