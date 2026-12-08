package tech.templar.base.mixins;

import java.util.Set;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.util.render.AnimationSlotBudget;

@Mixin(value = GuiRenderer.class, priority = 900)
public abstract class ImmediatelyFastGuiAtlasCompatMixin {
   @Inject(method = "immediatelyFast$prepareAnimatedItemAtlas", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
   private void templar$keepPacedIconsInPersistentAtlas(Set<Object> identities, int slotSize, CallbackInfoReturnable<Boolean> cir) {
      if (AnimationSlotBudget.retainsAnimatedSlots()) {
         cir.setReturnValue(false);
      }
   }
}
