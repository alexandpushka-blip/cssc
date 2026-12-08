package tech.templar.base.mixins;

import java.util.List;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.options.SkinCustomizationScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.util.player.GetStyleUtil;
import tech.templar.util.player.Selected;

@Mixin(SkinCustomizationScreen.class)
public abstract class SkinCustomizationCapeMixin {
   @Inject(method = "addOptions", at = @At("TAIL"))
   private void templar$addCapeSelection(CallbackInfo ci) {
      CycleButton<Selected> selector = CycleButton.builder(Selected::label, GetStyleUtil.getStyle())
         .withValues(Selected.values())
         .create(Component.translatable("templar.cosmetics.cape.style"), (button, style) -> GetStyleUtil.setStyle(style));
      ((SettingsSubScreenAccessor)this).templar$optionsList().addSmall(List.of(selector));
   }
}
