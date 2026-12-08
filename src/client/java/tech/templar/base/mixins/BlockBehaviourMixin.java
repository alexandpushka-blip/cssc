package tech.templar.base.mixins;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import tech.templar.base.event.SetSpeedEvent;

@Mixin(BlockBehaviour.class)
public abstract class BlockBehaviourMixin {
   @Redirect(
      method = "getDestroyProgress",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F")
   )
   private float redirectDestroySpeed(Player player, BlockState state) {
      SetSpeedEvent event = new SetSpeedEvent(player.getDestroySpeed(state));
      event.post();
      return event.getSpeed();
   }
}
