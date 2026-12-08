package tech.templar.util.player;

import lombok.Generated;
import net.minecraft.world.item.ItemStack;

public class SlotStacks {
   public ItemStack slotStack;
   public ItemStack carriedStack;

   @Generated
   public ItemStack getSlotStack() {
      return this.slotStack;
   }

   @Generated
   public ItemStack getCarriedStack() {
      return this.carriedStack;
   }

   @Generated
   public SlotStacks(ItemStack slotStack, ItemStack carriedStack) {
      this.slotStack = slotStack;
      this.carriedStack = carriedStack;
   }
}
