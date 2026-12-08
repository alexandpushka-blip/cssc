package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer.BakingContext;
import net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked;
import net.minecraft.world.level.block.SkullBlock.Types;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.render.SkullModel;

@Mixin(net.minecraft.client.renderer.item.SpecialModelWrapper.Unbaked.class)
public abstract class LegacyPlayerHeadModelMixin {
   @WrapOperation(
      method = "bake",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/special/SpecialModelRenderer$Unbaked;bake(Lnet/minecraft/client/renderer/special/SpecialModelRenderer$BakingContext;)Lnet/minecraft/client/renderer/special/SpecialModelRenderer;"
      )
   )
   private SpecialModelRenderer<?> templar$restoreProfileAwareLegacyHead(Unbaked<?> unbaked, BakingContext context, Operation<SpecialModelRenderer<?>> original) {
      if (unbaked instanceof net.minecraft.client.renderer.special.SkullSpecialRenderer.Unbaked skull && skull.kind() == Types.PLAYER) {
         SpecialModelRenderer<?> renderer = SkullModel.bake(context, skull.kind(), skull.textureOverride(), skull.animation());
         if (renderer != null) {
            return renderer;
         }
      }

      return (SpecialModelRenderer<?>)original.call(new Object[]{unbaked, context});
   }
}
