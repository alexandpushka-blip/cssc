package tech.templar.base.mixins;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.client.Minecraft;
import tech.templar.features.module.combat.KillAura;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.base.event.EntityMoveRelativeEvent;
import tech.templar.base.event.GetSpeedEvent;
import tech.templar.base.event.EventBus;

@Mixin(Entity.class)
public class EntityMixin {
   @Redirect(method = "moveRelative", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/world/entity/Entity;getInputVector(Lnet/minecraft/world/phys/Vec3;FF)Lnet/minecraft/world/phys/Vec3;"))
   private Vec3 templar$freeCorrection(Vec3 input, float speed, float yaw) {
      float movementYaw = (Object)this == Minecraft.getInstance().player ? KillAura.movementYaw(yaw) : yaw;
      return Entity.getInputVector(input, speed, movementYaw);
   }

   @Inject(method = "moveRelative", at = @At("TAIL"))
   private void onMove(float speed, Vec3 input, CallbackInfo ci) {
      EntityMoveRelativeEvent event = new EntityMoveRelativeEvent((Entity)(Object)this);
      EventBus.post(event);
   }

   @Inject(method = "moveRelative", at = @At("HEAD"), cancellable = true)
   private void onMove2(float speed, Vec3 input, CallbackInfo ci) {
      GetSpeedEvent event = new GetSpeedEvent(speed, input);
      EventBus.post(event);
      if (event.isCancelled()) {
         ci.cancel();
      }
   }

}
