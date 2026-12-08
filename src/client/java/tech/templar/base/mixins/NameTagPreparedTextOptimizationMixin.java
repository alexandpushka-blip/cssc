package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.PreparedText;
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tech.templar.render.FontGenerationUtil;
import tech.templar.util.text.PreparedTextAccess;
import tech.templar.util.text.PreparedTextFactory;

@Mixin(NameTagFeatureRenderer.class)
public abstract class NameTagPreparedTextOptimizationMixin {
   @WrapOperation(
      method = "prepareText",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/Font;prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;"
      )
   )
   private static PreparedText templar$reuseNameTag(
      Font font,
      FormattedCharSequence text,
      float x,
      float y,
      int color,
      boolean shadow,
      boolean includeEmpty,
      int background,
      Operation<PreparedText> original
   ) {
      return FontGenerationUtil.ENABLED && font.getClass() == Font.class && RenderSystem.isOnRenderThread()
         ? PreparedTextFactory.prepare(
            ((PreparedTextAccess)font).templar$preparedWorldText(), font, text, x, y, color, shadow, includeEmpty, background, original
         )
         : (PreparedText)original.call(new Object[]{font, text, x, y, color, shadow, includeEmpty, background});
   }
}
