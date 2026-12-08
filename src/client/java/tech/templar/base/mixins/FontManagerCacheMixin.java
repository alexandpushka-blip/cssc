package tech.templar.base.mixins;

import net.minecraft.client.gui.font.FontManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.render.FontGenerationUtil;

@Mixin(FontManager.class)
public abstract class FontManagerCacheMixin {
   @Inject(method = {"apply", "updateOptions", "close"}, at = @At("TAIL"))
   private void templar$invalidateWidths(CallbackInfo ci) {
      FontGenerationUtil.invalidateFonts();
   }
}
