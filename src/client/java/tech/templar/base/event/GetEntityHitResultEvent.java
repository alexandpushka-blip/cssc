package tech.templar.base.event;
import tech.templar.base.event.Event;

import lombok.Generated;
import net.minecraft.world.phys.EntityHitResult;

public class GetEntityHitResultEvent extends Event {
   public final EntityHitResult entityHitResult;

   @Generated
   public EntityHitResult getEntityHitResult() {
      return this.entityHitResult;
   }

   @Generated
   public GetEntityHitResultEvent(EntityHitResult entityHitResult) {
      this.entityHitResult = entityHitResult;
   }
}
