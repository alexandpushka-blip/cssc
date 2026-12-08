package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.renderer.chunk.VisGraph;
import net.minecraft.client.renderer.chunk.SectionCompiler.Results;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import tech.templar.util.render.Build;
import tech.templar.world.BlockSelection;
import tech.templar.ui.GrassOverlayRules;

@Mixin(SectionCompiler.class)
public class SectionCompilerMixin {
   @WrapMethod(method = "compile")
   private Results templar$clipSnapshot(
      SectionPos section, RenderSectionRegion region, VertexSorting sorting, SectionBufferBuilderPack buffers, Operation<Results> original
   ) {
      Build previous = BlockSelection.beginBuild(true);

      try {
         return (Results)original.call(new Object[]{section, region, sorting, buffers});
      } finally {
         BlockSelection.endBuild(previous);
      }
   }

   @ModifyVariable(method = "getOrBeginLayer", at = @At("HEAD"), argsOnly = true)
   private ChunkSectionLayer templar$transparentLayer(ChunkSectionLayer layer) {
      return BlockSelection.layer(layer);
   }

   @WrapOperation(
      method = "compile",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/VisGraph;setOpaque(Lnet/minecraft/core/BlockPos;)V")
   )
   private void templar$transparentOcclusion(VisGraph graph, BlockPos pos, Operation<Void> original) {
      if (!BlockSelection.contains(pos)) {
         original.call(new Object[]{graph, pos});
      }
   }

   @WrapOperation(
      method = "compile",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;tesselateBlock(Lnet/minecraft/client/renderer/block/BlockQuadOutput;FFFLnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;J)V"
      )
   )
   private void templar$tagWindVertices(
      ModelBlockRenderer renderer,
      BlockQuadOutput output,
      float x,
      float y,
      float z,
      BlockAndTintGetter level,
      BlockPos pos,
      BlockState state,
      BlockStateModel model,
      long seed,
      Operation<Void> original
   ) {
       original.call(new Object[]{renderer, GrassOverlayRules.wrap(BlockSelection.wrap(output, pos), state, pos), x, y, z, level, pos, state, model, seed});
   }
}
