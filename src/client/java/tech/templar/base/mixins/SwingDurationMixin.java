package tech.templar.base.mixins;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.features.module.visuals.SwingAnimations;

@Mixin(LivingEntity.class)
public abstract class SwingDurationMixin {
    @Inject(method = "getCurrentSwingDuration()I", at = @At("RETURN"), cancellable = true)
    private void templar$swingDuration(CallbackInfoReturnable<Integer> cir) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || !((Object) this instanceof LocalPlayer player) || player != client.player) return;

        SwingAnimations animations = SwingAnimations.getInstance();
        if (animations != null && animations.shouldOverrideVanilla()) {
            // Retain the item's duration and haste/fatigue result before applying the donor speed multiplier.
            cir.setReturnValue(animations.getSwingDuration(cir.getReturnValueI(), player.swinging, player.swingTime));
        }
    }
}
