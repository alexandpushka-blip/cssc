package tech.templar.base.mixins;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import tech.templar.util.net.Firework;
import tech.templar.world.AttachedEntityAccess;

@Mixin(FireworkRocketEntity.class)
public abstract class FireworkRocketEntityMixin implements AttachedEntityAccess {
   @Shadow
   private LivingEntity attachedToEntity;

   @Override
   public LivingEntity templar$getAttachedToEntity() {
      return this.attachedToEntity;
   }

   @ModifyArg(
      method = "tick",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"),
      index = 0
   )
   private Vec3 modifyBoostedVelocity(Vec3 velocity) {
      if (this.attachedToEntity == null) {
         return velocity;
      }

      Firework event = new Firework(this.attachedToEntity, this.attachedToEntity.getDeltaMovement(), velocity);
      event.post();
      return event.getVelocity();
   }
}
