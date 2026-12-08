package tech.templar.base.mixins;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.WaterFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.features.module.visuals.Ambience;
import tech.templar.render.ambience.AmbienceAtmosphere;

/** Keep the ocean's clear-water profile when the camera enters an actual water block. */
@Mixin(WaterFogEnvironment.class)
public abstract class OceanFogMixin {
    @Inject(method = "getBaseColor", at = @At("HEAD"), cancellable = true)
    private void templar$oceanWaterColor(ClientLevel level, Camera camera, int distance, float partialTick,
                                         CallbackInfoReturnable<Integer> cir) {
        if (Ambience.weather() == Ambience.Weather.OCEAN) {
            cir.setReturnValue(AmbienceAtmosphere.fogColor());
        }
    }

    @Inject(method = "setupFog", at = @At("TAIL"))
    private void templar$oceanWaterDistance(FogData data, Camera camera, ClientLevel level, float distance,
                                            DeltaTracker delta, CallbackInfo ci) {
        if (Ambience.weather() == Ambience.Weather.OCEAN) {
            AmbienceAtmosphere.applyFog(data, distance);
        }
    }
}
