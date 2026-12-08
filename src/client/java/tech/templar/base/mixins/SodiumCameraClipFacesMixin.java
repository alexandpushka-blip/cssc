package tech.templar.base.mixins;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.world.BlockSelection;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext", remap = false)
public abstract class SodiumCameraClipFacesMixin {
   @Shadow
   protected BlockPos pos;

   @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true, require = 0)
   private void templar$transparentNeighbour(Direction face, CallbackInfoReturnable<Boolean> cir) {
      if (BlockSelection.contains(this.pos.getX() + face.getStepX(), this.pos.getY() + face.getStepY(), this.pos.getZ() + face.getStepZ())) {
         cir.setReturnValue(true);
      }
   }
}
