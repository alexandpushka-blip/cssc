package tech.templar.base.mixins;

import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.render.ambience.AmbienceAtmosphere;

@Mixin(ClientLevel.class)
public abstract class AmbienceWeatherEffectsMixin {
    /** 26.2 moved rain splash particles and both rain sounds here from the weather renderer. */
    @Inject(method = "tickWeatherEffects()V", at = @At("HEAD"), cancellable = true)
    private void templar$ambienceWeatherEffects(CallbackInfo ci) {
        if (AmbienceAtmosphere.active()) {
            ci.cancel();
        }
    }
}
