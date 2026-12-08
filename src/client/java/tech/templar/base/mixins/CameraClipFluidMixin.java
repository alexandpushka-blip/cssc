package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.FluidRenderer.Output;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.render.OpacityVertexConsumer;
import tech.templar.world.BlockSelection;

@Mixin(FluidRenderer.class)
public abstract class CameraClipFluidMixin {
   @WrapMethod(method = "tesselate")
   private void templar$transparentFluid(BlockAndTintGetter level, BlockPos pos, Output output, BlockState state, FluidState fluid, Operation<Void> original) {
      Output actual = BlockSelection.contains(pos)
         ? layer -> new OpacityVertexConsumer(output.getBuilder(ChunkSectionLayer.TRANSLUCENT), BlockSelection.opacity(pos), false)
         : output;
      original.call(new Object[]{level, pos, actual, state, fluid});
   }

   @WrapOperation(
      method = "tesselate",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/block/FluidRenderer;isFaceOccludedByNeighbor(Lnet/minecraft/core/Direction;FLnet/minecraft/world/level/block/state/BlockState;)Z"
      )
   )
   private boolean templar$fluidBehindTransparentBlock(
      Direction face, float height, BlockState neighbour, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos
   ) {
      return !BlockSelection.contains(pos.getX() + face.getStepX(), pos.getY() + face.getStepY(), pos.getZ() + face.getStepZ())
         && (Boolean)original.call(new Object[]{face, height, neighbour});
   }
}
