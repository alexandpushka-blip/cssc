package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.DefaultMaterials;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.Material;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import tech.templar.world.BlockSelection;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class SodiumCameraClipBlockMixin {
   @Unique
   private boolean templar$transparentBlock;

   @WrapMethod(method = "renderModel")
   private void templar$clipBlockScope(BlockStateModel model, BlockState state, BlockPos pos, BlockPos origin, Operation<Void> original) {
      boolean previous = this.templar$transparentBlock;
      this.templar$transparentBlock = BlockSelection.contains(pos);

      try {
         original.call(new Object[]{model, state, pos, origin});
      } finally {
         this.templar$transparentBlock = previous;
      }
   }

   @ModifyVariable(method = "bufferQuad", at = @At("HEAD"), argsOnly = true, require = 0)
   private Material templar$translucentMaterial(Material material) {
      return this.templar$transparentBlock ? DefaultMaterials.TRANSLUCENT : material;
   }

   @ModifyExpressionValue(
      method = "bufferQuad",
      at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/model/MutableQuadViewImpl;baseColor(I)I"),
      require = 0
   )
   private int templar$blockAlpha(int color) {
      return this.templar$transparentBlock ? BlockSelection.color(color) : color;
   }
}
