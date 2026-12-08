package tech.templar.base.mixins;

import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.features.module.visuals.CustomWorld;

@Mixin(Level.class)
public class LevelWeatherMixin {
    @Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
    private void templar$rain(float delta, CallbackInfoReturnable<Float> cir) {
        float level = CustomWorld.rainLevel();
        if (level >= 0.0F) cir.setReturnValue(level);
    }

    @Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
    private void templar$thunder(float delta, CallbackInfoReturnable<Float> cir) {
        float level = CustomWorld.thunderLevel();
        if (level >= 0.0F) cir.setReturnValue(level);
    }
}
