package tech.templar.base.mixins;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.TotemParticle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.features.module.visuals.Removals;

@Mixin(ParticleEngine.class)
public abstract class TotemPopParticleMixin {
    @Inject(
        method = "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;)V",
        at = @At("HEAD"), cancellable = true
    )
    private void templar$skipTotemEmitter(Entity entity, ParticleOptions options, CallbackInfo ci) {
        if (options.getType() == ParticleTypes.TOTEM_OF_UNDYING && Removals.shouldRemoveTotemPop("emitter")) ci.cancel();
    }

    @Inject(
        method = "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V",
        at = @At("HEAD"), cancellable = true
    )
    private void templar$skipTimedTotemEmitter(Entity entity, ParticleOptions options, int lifetime, CallbackInfo ci) {
        if (options.getType() == ParticleTypes.TOTEM_OF_UNDYING && Removals.shouldRemoveTotemPop("emitter.timed")) ci.cancel();
    }

    @Inject(
        method = "makeParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void templar$skipTotemProvider(ParticleOptions options, double x, double y, double z,
                                           double velocityX, double velocityY, double velocityZ,
                                           CallbackInfoReturnable<Particle> cir) {
        if (options.getType() == ParticleTypes.TOTEM_OF_UNDYING && Removals.shouldRemoveTotemPop("makeParticle")) {
            cir.setReturnValue(null);
        }
    }

    @Inject(
        method = "createParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void templar$removeTotemPop(ParticleOptions options, double x, double y, double z,
                                        double velocityX, double velocityY, double velocityZ,
                                        CallbackInfoReturnable<Particle> cir) {
        if (options.getType() == ParticleTypes.TOTEM_OF_UNDYING && Removals.shouldRemoveTotemPop("createParticle")) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "add(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true)
    private void templar$discardExistingTotemParticle(Particle particle, CallbackInfo ci) {
        if (particle instanceof TotemParticle && Removals.shouldRemoveTotemPop("add")) {
            ci.cancel();
        }
    }
}
