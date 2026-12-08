package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.caffeinemc.mods.sodium.client.model.color.ColorProvider;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.buffers.ChunkModelBuilder;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.Material;
import net.caffeinemc.mods.sodium.client.render.chunk.translucent_sorting.TranslucentGeometryCollector;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexEncoder.Vertex;
import net.caffeinemc.mods.sodium.client.world.LevelSlice;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.world.BlockSelection;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer", remap = false)
public abstract class SodiumCameraClipFluidMixin {
   @Shadow
   @Final
   private Vertex[] vertices;
   @Unique
   private boolean templar$transparentFluid;

   @WrapMethod(method = "render")
   private void templar$fluidAlphaScope(
      LevelSlice level,
      BlockState state,
      FluidState fluid,
      BlockPos pos,
      BlockPos origin,
      TranslucentGeometryCollector collector,
      ChunkModelBuilder builder,
      Material material,
      ColorProvider<FluidState> colors,
      FluidModel model,
      Operation<Void> original
   ) {
      boolean previous = this.templar$transparentFluid;
      this.templar$transparentFluid = BlockSelection.contains(pos);

      try {
         original.call(new Object[]{level, state, fluid, pos, origin, collector, builder, material, colors, model});
      } finally {
         this.templar$transparentFluid = previous;
      }
   }

   @Inject(
      method = "writeQuad",
      at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/terrain/material/Material;isTranslucent()Z"),
      require = 0
   )
   private void templar$fluidAlpha(CallbackInfo ci) {
      if (this.templar$transparentFluid) {
         for (Vertex vertex : this.vertices) {
            vertex.color = BlockSelection.color(vertex.color);
         }
      }
   }

   @Inject(method = "isFullBlockFluidSideVisible", at = @At("HEAD"), cancellable = true, require = 0)
   private void templar$fluidBesideTransparentBlock(BlockGetter level, BlockPos pos, Direction face, FluidState fluid, CallbackInfoReturnable<Boolean> cir) {
      int x = pos.getX() + face.getStepX();
      int y = pos.getY() + face.getStepY();
      int z = pos.getZ() + face.getStepZ();
      if (BlockSelection.contains(x, y, z) && level.getBlockState(new BlockPos(x, y, z)).getFluidState().isEmpty()) {
         cir.setReturnValue(true);
      }
   }

   @Inject(
      method = "isFluidSideExposed(Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;F)Z",
      at = @At("HEAD"),
      cancellable = true,
      require = 0
   )
   private void templar$fluidBehindTransparentBlock(
      BlockAndTintGetter level, BlockState state, BlockPos neighbour, Direction face, float height, CallbackInfoReturnable<Boolean> cir
   ) {
      if (height > 0.0F && BlockSelection.contains(neighbour)) {
         cir.setReturnValue(true);
      }
   }
}
