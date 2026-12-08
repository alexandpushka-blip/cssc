import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import tech.templar.util.player.AuraFreeCorrection;

/** Reproduces two Move passes, intermediate yaw changes, and the movement packet using production helpers. */
public final class AuraMovementCorrectionVerification {
   private static final Object PLAYER = new Object(), CONNECTION = new Object();
   private static final Input FORWARD = new Input(true, false, false, false, true, false, true);
   private static int assertions;

   public static int verify() {
      net.minecraft.SharedConstants.tryDetectVersion();
      net.minecraft.server.Bootstrap.bootStrap();
      assertions = 0;
      verifyFinalInputPass();
      verifyTickYaw();
      verifySectorHysteresis();
      verifyMovementAgreement();
      verifyLifecycle();
      return assertions;
   }

   private static void verifyFinalInputPass() {
      AuraFreeCorrection correction = new AuraFreeCorrection();
      // A later movement handler has replaced W with strafe. The final packet and travel must both use that result.
      Input corrected = correction.capture(PLAYER, CONNECTION, 1, FORWARD, new Vec2(-1.0F, 0.0F), 0.0F, 90.0F);
      require(corrected.forward() && !corrected.left() && !corrected.right(), "Correction uses the first Move pass instead of the final vector");
      Vec3 actual = acceleration(AuraFreeCorrection.movement(corrected), correction.yaw(PLAYER, CONNECTION, 1, -40.0F));
      Vec3 intended = acceleration(new Vec2(-1.0F, 0.0F), 0.0F);
      require(actual.distanceToSqr(intended) < 1.0E-10, "The final corrected vector no longer matches intended movement");
      Input idle = correction.capture(PLAYER, CONNECTION, 2, FORWARD, Vec2.ZERO, 0.0F, 90.0F);
      require(!idle.forward() && !idle.backward() && !idle.left() && !idle.right() && !idle.sprint(),
         "A later movement lock leaves server forward or sprint pressed");
      require(idle.jump() && !idle.shift(), "Movement correction discards jump/sneak state");
   }

   private static void verifyTickYaw() {
      AuraFreeCorrection correction = new AuraFreeCorrection();
      Input corrected = correction.capture(PLAYER, CONNECTION, 10, FORWARD, new Vec2(0.0F, 1.0F), 15.0F, 75.0F);
      float captured = correction.yaw(PLAYER, CONNECTION, 10, 160.0F);
      require(captured == 75.0F, "Movement uses a rotation from after keyboard correction");
      Rot movementPacket = new Rot(captured, 0.0F, false, false);
      Vec3 local = acceleration(AuraFreeCorrection.movement(corrected), captured);
      Vec3 server = acceleration(AuraFreeCorrection.movement(corrected), movementPacket.getYRot(0.0F));
      require(local.distanceToSqr(server) < 1.0E-12, "Input, local acceleration and the sent rotation disagree");
      Vec3 jump = Entity.getInputVector(new Vec3(0.0, 0.0, 1.0), .2F, captured);
      Vec3 serverJump = Entity.getInputVector(new Vec3(0.0, 0.0, 1.0), .2F, movementPacket.getYRot(0.0F));
      require(jump.distanceToSqr(serverJump) < 1.0E-12, "Sprint-jump uses a different yaw from the movement packet");
      require(correction.capture(PLAYER, CONNECTION, 10, FORWARD, new Vec2(0.0F, 1.0F), 15.0F, 160.0F) == corrected,
         "One tick applies Free correction more than once");
      require(correction.yaw(PLAYER, CONNECTION, 11, 160.0F) == 160.0F, "The next tick reuses a stale yaw");
      correction.capture(PLAYER, CONNECTION, 11, FORWARD, new Vec2(0.0F, 1.0F), 15.0F, 160.0F);
      require(correction.yaw(PLAYER, CONNECTION, 11, 0.0F) == 160.0F, "A new tick does not capture its new combat yaw");
   }

   private static void verifySectorHysteresis() {
      AuraFreeCorrection correction = new AuraFreeCorrection();
      Input first = correction.capture(PLAYER, CONNECTION, 0, FORWARD, new Vec2(0.0F, 1.0F), 0.0F, 20.0F);
      require(first.forward() && !first.left(), "Wrong initial movement sector");
      for (int tick = 1; tick <= 80; tick++) {
         Input atBoundary = correction.capture(PLAYER, CONNECTION, tick, FORWARD, new Vec2(0.0F, 1.0F),
            0.0F, 22.5F + (tick % 2 == 0 ? .4F : -.4F));
         require(atBoundary.forward() && !atBoundary.left(), "Yaw noise toggles W/W+A on every tick");
      }
      Input changed = correction.capture(PLAYER, CONNECTION, 81, FORWARD, new Vec2(0.0F, 1.0F), 0.0F, 26.0F);
      require(changed.forward() && changed.left(), "Correction never changes sector after crossing hysteresis");
      Input reversed = correction.capture(PLAYER, CONNECTION, 82, FORWARD, new Vec2(0.0F, -1.0F), 0.0F, 26.0F);
      require(reversed.backward() && reversed.right() && !reversed.sprint(), "A changed movement key inherits hysteresis from the old input");
   }

   private static void verifyMovementAgreement() {
      for (int forward = -1; forward <= 1; forward++) {
         for (int strafe = -1; strafe <= 1; strafe++) {
            AuraFreeCorrection correction = new AuraFreeCorrection();
            int tick = 0;
            for (int yaw = -540; yaw <= 540; yaw++) {
               Input physical = new Input(forward > 0, forward < 0, strafe > 0, strafe < 0, true, false, true);
               Vec2 finalVector = new Vec2(strafe, forward).normalized();
               Input corrected = correction.capture(PLAYER, CONNECTION, tick, physical, finalVector, 13.0F, yaw);
               Vec2 vector = AuraFreeCorrection.movement(corrected);
               float physicsYaw = correction.yaw(PLAYER, CONNECTION, tick, yaw + 35.0F);
               Rot sent = new Rot(physicsYaw, 0.0F, false, false);
               Vec2 packetVector = new Vec2((corrected.left() ? 1 : 0) - (corrected.right() ? 1 : 0),
                  (corrected.forward() ? 1 : 0) - (corrected.backward() ? 1 : 0)).normalized();
               require(vector.x == packetVector.x && vector.y == packetVector.y, "Client vector is inconsistent with serialized keys");
               require(vector.lengthSquared() <= 1.00001F, "Free correction amplifies diagonal input");
               for (float slowdown : new float[]{1.0F, .3F, .2F}) {
                  Vec3 clientAcceleration = acceleration(vector.scale(slowdown), physicsYaw);
                  Vec3 serverAcceleration = acceleration(packetVector.scale(slowdown), sent.getYRot(0.0F));
                  require(clientAcceleration.distanceToSqr(serverAcceleration) < 1.0E-12,
                     "Walking/sneaking/item-use acceleration disagrees with the sent controls/yaw");
               }
               if (forward != 0 || strafe != 0) {
                  Vec3 desired = acceleration(finalVector, 13.0F).normalize();
                  Vec3 actual = acceleration(vector, physicsYaw).normalize();
                  double error = Math.toDegrees(Math.acos(Math.clamp(desired.dot(actual), -1.0, 1.0)));
                  require(error <= 25.01, "Free movement leaves the nearest sector plus bounded hysteresis");
               } else {
                  require(vector.lengthSquared() == 0.0F, "Idle input gains movement");
               }
               require(!corrected.sprint() || corrected.forward() && !corrected.backward() && !corrected.shift(),
                  "Corrected packet requests sprint without legal forward input");
               require(corrected.jump(), "Free correction changes the jump key");
               tick++;
            }
         }
      }
   }

   private static void verifyLifecycle() {
      AuraFreeCorrection correction = new AuraFreeCorrection();
      correction.capture(PLAYER, CONNECTION, Integer.MAX_VALUE, FORWARD, new Vec2(0.0F, 1.0F), 0.0F, 55.0F);
      require(correction.yaw(new Object(), CONNECTION, Integer.MAX_VALUE, -30.0F) == -30.0F, "Respawn inherits a previous player's movement yaw");
      require(correction.yaw(PLAYER, new Object(), Integer.MAX_VALUE, -30.0F) == -30.0F, "Reconnect inherits an old movement yaw");
      require(correction.yaw(PLAYER, CONNECTION, Integer.MIN_VALUE, -30.0F) == -30.0F, "Tick overflow reuses stale movement state");
      correction.clear();
      require(correction.yaw(PLAYER, CONNECTION, Integer.MAX_VALUE, -30.0F) == -30.0F, "Disabled correction retains a frozen yaw");
      require(correction.capture(PLAYER, CONNECTION, 1, FORWARD, new Vec2(0.0F, 1.0F), Float.NaN, 55.0F) == FORWARD,
         "Invalid camera yaw corrupts input");
      require(correction.yaw(PLAYER, CONNECTION, 1, -30.0F) == -30.0F, "Invalid capture leaves an old yaw active");
   }

   private static Vec3 acceleration(Vec2 input, float yaw) {
      return Entity.getInputVector(new Vec3(input.x * .98F, 0.0, input.y * .98F), .1F, yaw);
   }

   private static void require(boolean condition, String message) { assertions++; if (!condition) throw new AssertionError(message); }
}
