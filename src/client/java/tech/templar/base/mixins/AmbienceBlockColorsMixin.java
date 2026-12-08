package tech.templar.base.mixins;

import net.minecraft.client.color.block.BlockColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.render.ambience.AmbienceAtmosphere;

@Mixin(BlockColors.class)
public abstract class AmbienceBlockColorsMixin {
    @Inject(method = "createDefault()Lnet/minecraft/client/color/block/BlockColors;", at = @At("RETURN"))
    private static void templar$registerSeasonalTints(CallbackInfoReturnable<BlockColors> cir) {
        AmbienceAtmosphere.installTintSources(cir.getReturnValue());
    }
}
