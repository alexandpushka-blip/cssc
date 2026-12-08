package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.MovingBlockFeatureRenderer;
import net.minecraft.client.renderer.feature.MovingBlockFeatureRenderer.Submit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import tech.templar.util.render.Build;
import tech.templar.world.BlockSelection;

@Mixin(MovingBlockFeatureRenderer.class)
public abstract class CameraClipMovingBlockMixin {
   @WrapMethod(method = "buildGroup")
   private void templar$clipSnapshot(FeatureFrameContext context, List<Submit> submits, Operation<Void> original) {
      Build previous = BlockSelection.beginBuild();

      try {
         original.call(new Object[]{context, submits});
      } finally {
         BlockSelection.endBuild(previous);
      }
   }

   @WrapOperation(
      method = "buildGroup",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;tesselateBlock(Lnet/minecraft/client/renderer/block/BlockQuadOutput;FFFLnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;J)V"
      )
   )
   private void templar$transparentMovingBlock(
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
      original.call(new Object[]{renderer, BlockSelection.wrap(output, pos), x, y, z, level, pos, state, model, seed});
   }

   @ModifyVariable(method = "putBakedQuad", at = @At("HEAD"), argsOnly = true)
   private ChunkSectionLayer templar$transparentLayer(ChunkSectionLayer layer) {
      return BlockSelection.layer(layer);
   }
}
