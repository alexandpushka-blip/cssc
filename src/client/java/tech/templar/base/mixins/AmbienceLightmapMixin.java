package tech.templar.base.mixins;

import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.render.ambience.AmbienceAtmosphere;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class AmbienceLightmapMixin {
    @Shadow private boolean needsUpdate;
    @Unique private boolean templar$wasAmbienceActive;

    @Inject(method = "extract(Lnet/minecraft/client/renderer/state/LightmapRenderState;F)V", at = @At("HEAD"))
    private void templar$refreshAmbienceLight(LightmapRenderState state, float partialTick, CallbackInfo ci) {
        boolean active = AmbienceAtmosphere.active();
        // Extract fresh vanilla inputs before applying our values; restore immediately on disable.
        if (active || templar$wasAmbienceActive) {
            needsUpdate = true;
        }
        templar$wasAmbienceActive = active;
    }

    @Inject(method = "extract(Lnet/minecraft/client/renderer/state/LightmapRenderState;F)V", at = @At("TAIL"))
    private void templar$ambienceLight(LightmapRenderState state, float partialTick, CallbackInfo ci) {
        AmbienceAtmosphere.applyLightmap(state);
    }
}
