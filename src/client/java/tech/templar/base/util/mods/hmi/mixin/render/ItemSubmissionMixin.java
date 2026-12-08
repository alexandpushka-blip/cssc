package tech.templar.base.util.mods.hmi.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer.Submit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.render.HeldItemBatch;

@Mixin(SubmitNodeCollection.class)
public class ItemSubmissionMixin {
   @ModifyExpressionValue(method = "submitItem", at = @At(value = "NEW", target = "net/minecraft/client/renderer/feature/ItemFeatureRenderer$Submit"))
   private Submit hmi$markSubmission(Submit submit) {
      HeldItemBatch.mark(submit.pose());
      return submit;
   }
}
