package tech.templar.base.mixins;

import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.features.module.visuals.CustomWorld;

@Mixin(ClientClockManager.class)
public class LevelTimeMixin {
    @Inject(method = "getTotalTicks", at = @At("RETURN"), cancellable = true)
    private void templar$overrideClockTime(CallbackInfoReturnable<Long> cir) {
        cir.setReturnValue(CustomWorld.clockTime(cir.getReturnValue()));
    }
}
