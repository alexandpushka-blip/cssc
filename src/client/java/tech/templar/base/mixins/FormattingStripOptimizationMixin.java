package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.ChatFormatting;
import org.spongepowered.asm.mixin.Mixin;
import tech.templar.render.FontGenerationUtil;
import tech.templar.util.text.FormattingDetector;

@Mixin(ChatFormatting.class)
public abstract class FormattingStripOptimizationMixin {
   @WrapMethod(method = "stripFormatting")
   private static String templar$plainNames(String text, Operation<String> original) {
      return FontGenerationUtil.ENABLED && FormattingDetector.unchanged(text) ? text : (String)original.call(new Object[]{text});
   }
}
