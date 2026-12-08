package tech.templar.base.mixins;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.render.ambience.AmbienceAtmosphere;

/** Fluid fog uses separate environments. Mob-effect fog also reuses this base color, so guard it explicitly. */
@Mixin(AtmosphericFogEnvironment.class)
public abstract class AmbienceFogMixin {
    @Inject(method = "getBaseColor(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/Camera;IF)I",
        at = @At("HEAD"), cancellable = true)
    private void templar$ambienceFogColor(ClientLevel level, Camera camera, int distance, float partialTick,
                                         CallbackInfoReturnable<Integer> cir) {
        if (AmbienceAtmosphere.active()
            && !(camera.entity() instanceof LivingEntity entity
                && (entity.hasEffect(MobEffects.BLINDNESS) || entity.hasEffect(MobEffects.DARKNESS)))) {
            cir.setReturnValue(AmbienceAtmosphere.fogColor());
        }
    }

    @Inject(method = "setupFog(Lnet/minecraft/client/renderer/fog/FogData;Lnet/minecraft/client/Camera;Lnet/minecraft/client/multiplayer/ClientLevel;FLnet/minecraft/client/DeltaTracker;)V",
        at = @At("TAIL"))
    private void templar$ambienceFogDistance(FogData data, Camera camera, ClientLevel level, float distance,
                                            DeltaTracker delta, CallbackInfo ci) {
        AmbienceAtmosphere.applyFog(data, distance);
    }
}
