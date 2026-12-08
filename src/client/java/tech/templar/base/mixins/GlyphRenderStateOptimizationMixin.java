package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.util.math.MatrixPool;
import tech.templar.render.FontGenerationUtil;

@Mixin(GlyphRenderState.class)
public abstract class GlyphRenderStateOptimizationMixin {
   @WrapMethod(method = "buildVertices")
   private void templar$leaseMatrix(VertexConsumer output, Operation<Void> original) {
      if (!FontGenerationUtil.ENABLED) {
         original.call(new Object[]{output});
      } else {
         int depth = MatrixPool.depth();

         try {
            original.call(new Object[]{output});
         } finally {
            MatrixPool.restore(depth);
         }
      }
   }

   @WrapOperation(method = "buildVertices", at = @At(value = "NEW", target = "org/joml/Matrix4f"))
   private Matrix4f templar$reuseGlyphMatrix(Operation<Matrix4f> original) {
      return FontGenerationUtil.ENABLED ? MatrixPool.borrow() : (Matrix4f)original.call(new Object[0]);
   }
}
