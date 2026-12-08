package tech.templar.base.mixins;

import net.minecraft.world.level.block.LeavesBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.render.ambience.AmbienceAtmosphere;

@Mixin(LeavesBlock.class)
public abstract class AmbienceLeavesMixin {
    /** Leaf animation emits only cosmetic falling leaves and vanilla rain drips, not gameplay ticks. */
    @Inject(method = "animateTick(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V",
        at = @At("HEAD"), cancellable = true)
    private void templar$ambienceLeaves(CallbackInfo ci) {
        if (AmbienceAtmosphere.active()) {
            ci.cancel();
        }
    }
}
