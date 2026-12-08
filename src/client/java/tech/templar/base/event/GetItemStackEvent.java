package tech.templar.base.event;
import tech.templar.base.event.Event;

import lombok.Generated;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

public class GetItemStackEvent extends Event {
   public final ItemStack itemStack;
   public final BlockPos blockPos;

   @Generated
   public ItemStack getItemStack() {
      return this.itemStack;
   }

   @Generated
   public BlockPos getBlockPos() {
      return this.blockPos;
   }

   @Generated
   public GetItemStackEvent(ItemStack itemStack, BlockPos blockPos) {
      this.itemStack = itemStack;
      this.blockPos = blockPos;
   }
}
