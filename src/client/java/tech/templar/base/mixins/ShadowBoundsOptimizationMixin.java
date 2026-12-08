package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.feature.ShadowFeatureRenderer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.util.math.ShapeBounds;

@Mixin(ShadowFeatureRenderer.class)
public abstract class ShadowBoundsOptimizationMixin {
   @WrapOperation(
      method = "prepare",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/shapes/VoxelShape;bounds()Lnet/minecraft/world/phys/AABB;")
   )
   private AABB templar$knownFullCubeBounds(VoxelShape shape, Operation<AABB> original) {
      AABB hit = ShapeBounds.find(shape);
      return hit != null ? hit : (AABB)original.call(new Object[]{shape});
   }
}
