package tech.templar.util.world;
import tech.templar.util.math.PositionDelta;
import tech.templar.render.BlurAware;
import tech.templar.world.Entity;

import lombok.Generated;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;

public final class ElytraActiveUtil implements BlurAware {
   public static Vec3 elytraPredict(LivingEntity target) {
      if (target == null || mc.player == null || mc.level == null) {
         return Vec3.ZERO;
      }

      if (!(target instanceof Player)) {
         return target.position();
      }

      if (PositionDelta.positionDiff(target.oldPosition(), target.position()).scale(20.0).length() < 15.0) {
         return target.position();
      }

      Vec3 movement = target.position().subtract(target.oldPosition());
      Vec3 lookAngle = target.calculateViewVector(target.getInterpolation().yRot(), target.getInterpolation().xRot());

      for (net.minecraft.world.entity.Entity entity : mc.level.entitiesForRendering()) {
         if (entity instanceof FireworkRocketEntity rocket
            && (
               rocket.getOwner() != null && rocket.getOwner().getScoreboardName().equals(target.getScoreboardName())
                  || rocket.attachedToEntity != null && rocket.attachedToEntity.getScoreboardName().equals(target.getScoreboardName())
            )) {
            float mult = 1.5F;
            if (Math.abs(movement.x) > mult) {
               mult = Math.abs((float)movement.x);
            }

            if (Math.abs(movement.y) > mult) {
               mult = Math.abs((float)movement.y);
            }

            if (Math.abs(movement.z) > mult) {
               mult = Math.abs((float)movement.z);
            }

            return target.getInterpolation()
               .position()
               .add(lookAngle.x * 0.1 + lookAngle.x * 0.85F * 0.5, lookAngle.y * 0.1 + lookAngle.y * 0.85F * 0.5, lookAngle.z * 0.1 + lookAngle.z * 0.85F * 0.5);
         }
      }

      float leanAngle = target.getInterpolation().xRot() * (float) (Math.PI / 180.0);
      double lookHorLength = Math.sqrt(lookAngle.x * lookAngle.x + lookAngle.z * lookAngle.z);
      double moveHorLength = movement.horizontalDistance();
      double gravity = target.getEffectiveGravity();
      double liftForce = Mth.square(Math.cos(leanAngle));
      movement = movement.add(0.0, gravity * (-1.0 + liftForce * 0.75), 0.0);
      if (movement.y < 0.0 && lookHorLength > 0.0) {
         double convert = movement.y * -0.1 * liftForce;
         movement = movement.add(lookAngle.x * convert / lookHorLength, convert, lookAngle.z * convert / lookHorLength);
      }

      if (leanAngle < 0.0F && lookHorLength > 0.0) {
         double convert = moveHorLength * -Mth.sin(leanAngle) * 0.04;
         movement = movement.add(-lookAngle.x * convert / lookHorLength, convert * 3.2, -lookAngle.z * convert / lookHorLength);
      }

      if (lookHorLength > 0.0) {
         movement = movement.add(
            (lookAngle.x / lookHorLength * moveHorLength - movement.x) * 0.1, 0.0, (lookAngle.z / lookHorLength * moveHorLength - movement.z) * 0.1
         );
      }

      return target.getInterpolation().position().add(movement.multiply(0.99F, 0.98F, 0.99F));
   }

   @Generated
   public ElytraActiveUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
