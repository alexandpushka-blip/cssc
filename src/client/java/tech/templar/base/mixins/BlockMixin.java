package tech.templar.base.mixins;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.base.event.GetItemStackEvent;
import tech.templar.base.event.EventBus;

@Mixin(Block.class)
public class BlockMixin {
   @Inject(method = "setPlacedBy", at = @At("HEAD"))
   public void onPlaced(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack itemStack, CallbackInfo ci) {
      EventBus.post(new GetItemStackEvent(itemStack, pos));
   }
}
