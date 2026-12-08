package tech.templar.base.mixins;

import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemCooldowns.class)
public interface IItemCooldowns {
   @Accessor("cooldowns")
   Map<Identifier, ?> templar$getCooldowns();

   @Accessor("tickCount")
   int templar$getTickCount();
}
