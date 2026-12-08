package tech.templar.base.mixins;

import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.features.module.visuals.CustomWorld;
import tech.templar.features.module.visuals.Fullbright;

@Mixin(LightmapRenderStateExtractor.class)
public class LightmapExtractorMixin {
    @Shadow private boolean needsUpdate;
    @Unique private boolean templar$hadSkyEnvironment;

    @Inject(method = "extract", at = @At("HEAD"))
    private void templar$refreshSkyEnvironment(LightmapRenderState state, float partialTick, CallbackInfo ci) {
        boolean active = CustomWorld.skyEnvironmentActive() || CustomWorld.customLight()
            || CustomWorld.worldBrightnessActive() || Fullbright.isGammaActive();
        if (active || templar$hadSkyEnvironment) needsUpdate = true;
        templar$hadSkyEnvironment = active;
    }

    @Inject(method = "extract", at = @At("TAIL"))
    private void templar$tintLightmap(LightmapRenderState state, float partialTick, CallbackInfo ci) {
        if (!state.needsUpdate) return;
        if (CustomWorld.customLight()) {
            int color = CustomWorld.lightTintRgb();
            float r = (color >> 16 & 255) / 255.0F;
            float g = (color >> 8 & 255) / 255.0F;
            float b = (color & 255) / 255.0F;
            state.skyLightColor = templar$mutable(state.skyLightColor).set(r, g, b);
            state.blockLightTint = templar$mutable(state.blockLightTint).set(r * 1.05F, g * 1.05F, b * 1.05F);
            state.ambientColor = templar$mutable(state.ambientColor).set(r * 0.3F, g * 0.3F, b * 0.3F);
            state.skyFactor = 1.0F;
            state.brightness = 1.0F;
            state.darknessEffectScale = 0.0F;
            state.bossOverlayWorldDarkening = 0.0F;
        } else if (CustomWorld.skyEnvironmentActive()) {
            int color = CustomWorld.skyEnvironmentColor();
            state.skyLightColor = templar$mutable(state.skyLightColor).set((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F);
        }
        if (CustomWorld.worldBrightnessActive()) state.brightness *= CustomWorld.worldBrightness();
        if (Fullbright.isGammaActive()) state.brightness = Fullbright.GAMMA_STRENGTH;
        state.needsUpdate = true;
    }

    @Unique
    private static Vector3f templar$mutable(Vector3fc current) {
        return current instanceof Vector3f mutable && current != LightmapRenderStateExtractor.WHITE ? mutable : new Vector3f();
    }
}
