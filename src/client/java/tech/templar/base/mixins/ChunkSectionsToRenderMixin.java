package tech.templar.base.mixins;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import tech.templar.render.TerrainWaveRenderer;

@Mixin(ChunkSectionsToRender.class)
public class ChunkSectionsToRenderMixin {
    @Redirect(method = "renderGroup", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"))
    private void templar$swapWindPipeline(RenderPass pass, RenderPipeline pipeline) {
        RenderPipeline target = TerrainWaveRenderer.substitute(pipeline);
        pass.setPipeline(target);
        if (target != pipeline) TerrainWaveRenderer.bindParams(pass);
    }
}
