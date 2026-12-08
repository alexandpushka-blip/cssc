package tech.templar.base.mixins;

import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.features.module.visuals.CustomWorld;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Inject(method = "lambda$addSkyPass$0", at = @At("HEAD"), cancellable = true)
    private static void templar$skyShader(CallbackInfo ci) {
        if (CustomWorld.skyShaderActive()) {
            CustomWorld.renderSkyShader();
            ci.cancel();
        }
    }
}
