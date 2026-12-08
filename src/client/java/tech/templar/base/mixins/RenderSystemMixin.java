package tech.templar.base.mixins;

import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.Templar;
import tech.templar.util.render.CrmInstance;
import tech.templar.render.FontRegistry;
import tech.templar.util.render.GpuMatrixSnippet;

@Mixin(RenderSystem.class)
public class RenderSystemMixin {
   @Inject(method = "initRenderer", at = @At("TAIL"))
   private static void modifyInitRender(CallbackInfo ci) {
      GpuMatrixSnippet.initMod();
      Templar.getInstance().setCrmInstance(new CrmInstance(() -> 1));
      FontRegistry.init();
   }
}
