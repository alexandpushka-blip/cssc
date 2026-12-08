package tech.templar.base.mixins;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.render.ambience.AmbienceAtmosphere;

@Mixin(LevelRenderer.class)
public abstract class AmbienceLevelRendererMixin {
    @Shadow @Final private LevelTargetBundle targets;

    @Inject(method = "addSkyPass(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V",
        at = @At("HEAD"), cancellable = true)
    private void templar$ambienceSky(FrameGraphBuilder graph, CameraRenderState camera, GpuBufferSlice fog, CallbackInfo ci) {
        if (AmbienceAtmosphere.active()) {
            AmbienceAtmosphere.addSkyPass(graph, targets, camera);
            ci.cancel();
        }
    }

    @Inject(method = "addCloudsPass(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;Lnet/minecraft/client/CloudStatus;Lnet/minecraft/world/phys/Vec3;JFIFI)V",
        at = @At("HEAD"), cancellable = true)
    private void templar$ambienceClouds(CallbackInfo ci) {
        if (AmbienceAtmosphere.active()) {
            ci.cancel();
        }
    }

    @Inject(method = "addWeatherPass(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V",
        at = @At("HEAD"), cancellable = true)
    private void templar$ambiencePrecipitation(CallbackInfo ci) {
        if (AmbienceAtmosphere.weatherEffectsActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "close()V", at = @At("TAIL"))
    private void templar$closeAmbience(CallbackInfo ci) {
        AmbienceAtmosphere.close();
    }
}
