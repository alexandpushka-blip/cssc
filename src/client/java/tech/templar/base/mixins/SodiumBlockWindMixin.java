package tech.templar.base.mixins;

import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.features.module.visuals.CustomWorld;
import tech.templar.ui.GrassOverlayRules;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public class SodiumBlockWindMixin {
    @Unique private BlockState templar$windState;

    @Inject(method = "renderModel", at = @At("HEAD"), require = 0)
    private void templar$captureWindBlock(BlockStateModel model, BlockState state, BlockPos pos, BlockPos origin, CallbackInfo ci) {
        templar$windState = CustomWorld.windActive() ? state : null;
    }

    @Inject(method = "bufferQuad", at = @At("HEAD"), require = 0)
    private void templar$tagSodiumWindQuad(@Coerce Object quad, float[] brightness, @Coerce Object material, CallbackInfo ci) {
        if (templar$windState != null) GrassOverlayRules.tagSodium(quad, templar$windState);
    }
}
