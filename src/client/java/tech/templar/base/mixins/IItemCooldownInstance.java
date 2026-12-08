package tech.templar.base.mixins;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.world.item.ItemCooldowns$CooldownInstance")
public interface IItemCooldownInstance {
   @Accessor("startTime")
   int templar$getStartTime();

   @Accessor("endTime")
   int templar$getEndTime();
}
