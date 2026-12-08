package tech.templar.base.mixins;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import tech.templar.render.FontGenerationUtil;

@Mixin(targets = "net.minecraft.client.renderer.block.BlockModelLighter$Cache")
public abstract class BlockLightCacheOptimizationMixin {
   @ModifyConstant(method = {"getShadeBrightness", "lambda$new$2", "lambda$new$1", "lambda$new$0"}, constant = @Constant(intValue = 100))
   private int templar$regionWorkingSet(int original) {
      return FontGenerationUtil.ENABLED ? 2048 : original;
   }
}
