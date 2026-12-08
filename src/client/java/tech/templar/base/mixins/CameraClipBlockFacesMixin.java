package tech.templar.base.mixins;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.world.BlockSelection;

@Mixin(ModelBlockRenderer.class)
public abstract class CameraClipBlockFacesMixin {
   @Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
   private void templar$facesBehindTransparentBlocks(
      BlockAndTintGetter level, BlockState state, Direction face, BlockPos neighbour, CallbackInfoReturnable<Boolean> cir
   ) {
      if (BlockSelection.contains(neighbour)) {
         cir.setReturnValue(true);
      }
   }
}
