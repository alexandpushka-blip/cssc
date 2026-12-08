package tech.templar.base.mixins;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.resources.language.FormattedBidiReorder;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.SubStringSource;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.render.FontGenerationUtil;
import tech.templar.util.text.IsSimpleLtrUtil;

@Mixin(FormattedBidiReorder.class)
public abstract class FormattedBidiOptimizationMixin {
   @Inject(method = "reorder", at = @At(value = "NEW", target = "com/ibm/icu/text/Bidi"), cancellable = true)
   private static void templar$singleLtrRun(FormattedText text, boolean rtl, CallbackInfoReturnable<FormattedCharSequence> cir, @Local SubStringSource source) {
      if (FontGenerationUtil.ENABLED && !rtl) {
         String plain = source.getPlainText();
         if (IsSimpleLtrUtil.isSimpleLtr(plain)) {
            cir.setReturnValue(FormattedCharSequence.composite(source.substring(0, plain.length(), false)));
         }
      }
   }

   @Inject(method = "shape", at = @At("HEAD"), cancellable = true)
   private static void templar$skipUnneededArabicShaping(String text, CallbackInfoReturnable<String> cir) {
      if (FontGenerationUtil.ENABLED && IsSimpleLtrUtil.isSimpleLtr(text)) {
         cir.setReturnValue(text);
      }
   }
}
