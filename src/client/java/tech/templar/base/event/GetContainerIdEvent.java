package tech.templar.base.event;
import tech.templar.base.event.Event;
import tech.templar.base.event.EventPhase;

import lombok.Generated;
import net.minecraft.world.inventory.ContainerInput;

public class GetContainerIdEvent extends Event {
   public final int containerId;
   public final int slot;
   public final int button;
   public final ContainerInput containerInput;
   public final EventPhase type;
   public static boolean skip;

   @Generated
   public int getContainerId() {
      return this.containerId;
   }

   @Generated
   public int getSlot() {
      return this.slot;
   }

   @Generated
   public int getButton() {
      return this.button;
   }

   @Generated
   public ContainerInput getContainerInput() {
      return this.containerInput;
   }

   @Generated
   public EventPhase getType() {
      return this.type;
   }

   @Generated
   public GetContainerIdEvent(int containerId, int slot, int button, ContainerInput containerInput, EventPhase type) {
      this.containerId = containerId;
      this.slot = slot;
      this.button = button;
      this.containerInput = containerInput;
      this.type = type;
   }
}
