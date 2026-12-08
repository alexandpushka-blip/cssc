package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.features.module.visuals.CustomWorld;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @ModifyExpressionValue(method = "computeFogColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/environment/FogEnvironment;getBaseColor(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/Camera;IF)I"))
    private int templar$skyFogColor(int original, @Local(argsOnly = true) Camera camera) {
        return CustomWorld.skyEnvironmentActive() && camera.getFluidInCamera() == FogType.NONE ? CustomWorld.skyEnvironmentColor() : original;
    }

    @Inject(method = "setupFog", at = @At("RETURN"))
    private void templar$customFog(Camera camera, int viewDistance, DeltaTracker delta, float darkness, ClientLevel level, CallbackInfoReturnable<FogData> cir) {
        if (CustomWorld.customFog()) CustomWorld.applyFog(cir.getReturnValue());
        if (CustomWorld.atmosphericFogActive() && camera.getFluidInCamera() == FogType.NONE) {
            FogData fog = cir.getReturnValue();
            fog.environmentalStart = fog.environmentalEnd = 1.0E7F;
            fog.renderDistanceStart = fog.renderDistanceEnd = 1.0E7F;
            fog.skyEnd = fog.cloudEnd = 1.0E7F;
        }
    }
}
