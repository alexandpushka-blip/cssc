package tech.templar.base.mixins;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.Templar;
import tech.templar.features.module.movement.AutoSprint;
import tech.templar.render.BlurAware;

@Mixin(Player.class)
public class PlayerMixin {
   @Inject(method = "causeExtraKnockback", at = @At("HEAD"), cancellable = true)
   private void onTick(CallbackInfo ci) {
      if (Templar.getInstance().getModuleManager().find(AutoSprint.class).isEnabled()
         && Templar.getInstance().getModuleManager().find(AutoSprint.class).getKeepSprint().getValue()) {
         ci.cancel();
      }
   }
}
