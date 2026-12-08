import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import tech.templar.util.player.AuraFreeCorrection;
import tech.templar.util.player.TriggerInputSync;
import tech.templar.util.player.TriggerRaycast;
import tech.templar.util.player.TriggerRaycast.Candidate;
import tech.templar.util.player.TriggerRaycast.Ray;
import tech.templar.util.player.TriggerRotationSync;
import tech.templar.util.player.TriggerTiming;

public final class KillAuraVerification {
   private static final Object CONNECTION = new Object(), PLAYER = new Object(), TARGET = new Object();
   private static final Vec3 EYE = new Vec3(0.0, 1.62, 0.0);
   private static final double CLEAR = Double.POSITIVE_INFINITY;
   private static int assertions;

   public static void main(String[] args) {
      verifyFreeMovement();
      verifyInputIsolation();
      verifyServerReset();
      verifySilentRays();
      assertions += AuraMovementCorrectionVerification.verify();
      System.out.println("PASS: " + assertions + " KillAura checks; nearest-direction Free correction; final keyboard/vector agreement; tick yaw shared by movement/jump/packet; sector hysteresis; legal sprint input; server-only 2-4 tick release; restoration/reconnect; silent aim and walls");
   }

   private static void verifyFreeMovement() {
      for (int forward = -1; forward <= 1; forward++) {
         for (int strafe = -1; strafe <= 1; strafe++) {
            Input source = input(forward, strafe, true, true, true);
            for (int view = -720; view <= 720; view += 45) {
               for (int combat = -180; combat <= 180; combat += 5) {
                  Input corrected = AuraFreeCorrection.transform(source, view, combat);
                   require(corrected.jump() && corrected.shift(), "Free correction changes jump/sneak");
                   require(corrected.sprint() == (source.sprint() && corrected.forward() && !corrected.shift()),
                      "Free correction requests sprint while moving sideways/backward or sneaking");
                  Vec3 expected = movement(source, view), actual = movement(corrected, combat);
                  if (expected.lengthSqr() == 0.0) {
                     require(actual.lengthSqr() == 0.0, "Idle input begins to move");
                  } else {
                     require(actual.lengthSqr() > 0.0, "Corrected movement disappears at a rotation boundary");
                     double cosine = Math.clamp(expected.normalize().dot(actual.normalize()), -1.0, 1.0);
                      require(Math.toDegrees(Math.acos(cosine)) <= 22.51, "Movement does not select the nearest legal keyboard direction");
                     if ((view - combat) % 90 == 0) {
                        require(expected.distanceToSqr(actual) < 1.0E-8, "A quarter turn changes movement relative to the camera");
                     }
                  }
               }
            }
         }
      }
      Input opposing = new Input(true, true, true, true, false, false, false);
      Input corrected = AuraFreeCorrection.transform(opposing, 90.0F, -45.0F);
      require(!corrected.forward() && !corrected.backward() && !corrected.left() && !corrected.right(),
         "Opposing keys create unintended movement");
   }

   private static void verifyInputIsolation() {
      for (int bits = 0; bits < 128; bits++) {
         Input client = new Input(bit(bits, 0), bit(bits, 1), bit(bits, 2), bit(bits, 3), bit(bits, 4), bit(bits, 5), bit(bits, 6));
         Input server = TriggerInputSync.serverInput(client, true);
         require(!server.forward() && !server.sprint(), "Server reset keeps forward or sprint pressed");
         require(server.backward() == client.backward() && server.left() == client.left() && server.right() == client.right()
            && server.jump() == client.jump() && server.shift() == client.shift(), "Server reset changes unrelated controls");
         require(client.forward() == bit(bits, 0) && client.sprint() == bit(bits, 6), "Server reset mutates client input");
         require(TriggerInputSync.serverInput(client, false) == client, "Restoration does not use the current client input");
      }
   }

   private static void verifyServerReset() {
      Input client = input(1, 1, true, false, true);
      Input server = TriggerInputSync.serverInput(client, true);
      for (int ticks = 2; ticks <= 4; ticks++) {
         for (int startTick : new int[]{0, 100, Integer.MAX_VALUE}) {
            TriggerTiming timing = new TriggerTiming();
            TriggerInputSync sync = new TriggerInputSync();
            sync.sent(CONNECTION, PLAYER, command(Action.START_SPRINTING));
            sync.sent(CONNECTION, PLAYER, new ServerboundPlayerInputPacket(client));
            timing.beginReset(TARGET, startTick, ticks);
            require(!timing.inputTick(startTick), "Server forward is released without one tick of preparation");
            require(timing.inputTick(startTick + 1), "Server reset fails to start on the next input tick");
            require(!sync.released(CONNECTION, PLAYER), "Local timing alone fabricates a sent release");
            timing.movementSent(sync.released(CONNECTION, PLAYER), true);
            require(!timing.canAttackReset(TARGET), "Unsent input permits an attack");
            sync.sent(CONNECTION, PLAYER, new ServerboundPlayerInputPacket(server));
            require(!sync.released(CONNECTION, PLAYER), "Input false alone ignores active server sprint");
            sync.sent(CONNECTION, PLAYER, command(Action.STOP_SPRINTING));
            timing.movementSent(sync.released(CONNECTION, PLAYER), true);
            require(timing.canAttackReset(TARGET), "A queued input release and sprint stop never permit an attack");
            timing.attacked(50_000_000L, 560L);
            for (int elapsed = 0; elapsed < ticks; elapsed++) {
               require(timing.inputTick(startTick + 1 + elapsed), "Server release ends before its requested duration");
               require(client.forward() && client.sprint(), "The reset interrupts client movement");
            }
            require(!timing.inputTick(startTick + 1 + ticks), "Server reset exceeds 2-4 ticks");
            Input latest = input(-1, -1, false, true, false);
            sync.sent(CONNECTION, PLAYER, new ServerboundPlayerInputPacket(TriggerInputSync.serverInput(latest, false)));
            require(!timing.canAttackReset(TARGET) && !timing.ready(300_000_000L), "Restoration erases the post-hit cooldown");
         }
      }
      TriggerInputSync sync = new TriggerInputSync();
      require(!sync.released(CONNECTION, PLAYER), "An unknown connection is treated as a released input");
      require(!sync.sameInput(CONNECTION, PLAYER, server), "Unsent input is incorrectly deduplicated");
      sync.sent(CONNECTION, PLAYER, new ServerboundPlayerInputPacket(server));
      require(sync.sameInput(CONNECTION, PLAYER, server), "An actually queued duplicate input is not recognized");
      require(!sync.sameInput(new Object(), PLAYER, server) && !sync.sameInput(CONNECTION, new Object(), server),
         "Duplicate filtering crosses a connection or player boundary");
      require(sync.released(CONNECTION, PLAYER), "A new session with stopped sprint cannot release forward");
      sync.sent(CONNECTION, PLAYER, command(Action.START_SPRINTING));
      require(sync.sprinting(CONNECTION, PLAYER), "An actually queued sprint start is not tracked");
      require(!sync.released(CONNECTION, PLAYER), "A later sprint start leaves attack permission active");
      require(!sync.sameInput(CONNECTION, PLAYER, client), "A cancelled restoration is treated as already sent");
      sync.sent(CONNECTION, PLAYER, command(Action.STOP_SPRINTING));
      sync.sent(CONNECTION, PLAYER, new ServerboundPlayerInputPacket(client));
      require(!sync.released(CONNECTION, PLAYER), "Restored server forward keeps reset permission");
      sync.sent(new Object(), PLAYER, new ServerboundPlayerInputPacket(server));
      require(!sync.released(CONNECTION, PLAYER), "Reconnect inherits an old release");
      sync.sent(CONNECTION, new Object(), new ServerboundPlayerInputPacket(server));
      require(!sync.released(CONNECTION, PLAYER), "Respawn inherits an old release");
      sync.reset();
      require(!sync.released(CONNECTION, PLAYER), "Cleared input state allows an attack");
   }

   private static void verifySilentRays() {
      AABB box = new AABB(-0.3, 0.0, 2.0, 0.3, 1.8, 2.6);
      Candidate<Object> target = new Candidate<>(TARGET, box, box.move(100.0, 0.0, 0.0), false);
      List<Candidate<Object>> candidates = List.of(target);
      Ray aim = Ray.aimed(EYE, Vec3.directionFromRotation(0.0F, 0.0F), 3.0);
      Ray freeCamera = Ray.aimed(EYE, Vec3.directionFromRotation(0.0F, 90.0F), 3.0);
      require(TriggerRaycast.pickAim(aim, aim, candidates, CLEAR, CLEAR) != null,
         "Silent combat ray depends on rendered bounds or the visible camera");
      require(TriggerRaycast.pick(aim, freeCamera, aim, candidates, CLEAR, CLEAR, CLEAR) == null,
         "Trigger Bot lost its visible crosshair requirement");
      require(TriggerRaycast.pickAim(aim, null, candidates, CLEAR, CLEAR) == null, "Unknown sent rotation permits a silent hit");
      require(TriggerRaycast.pickAim(aim, freeCamera, candidates, CLEAR, CLEAR) == null, "Unsent Smooth rotation permits a hit");
      require(TriggerRaycast.pickAim(freeCamera, aim, candidates, CLEAR, CLEAR) == null, "A stale sent hit bypasses current aim");
      require(TriggerRaycast.pickAim(aim, aim, candidates, 1.0, CLEAR) == null, "Current combat ray ignores a wall");
      require(TriggerRaycast.pickAim(aim, aim, candidates, CLEAR, 1.0) == null, "Sent combat ray ignores a wall");
      Object blockingEntity = new Object();
      AABB foreground = new AABB(-0.3, 0.0, 1.0, 0.3, 1.8, 1.6);
      var intercepted = TriggerRaycast.pickAim(aim, aim,
         List.of(target, new Candidate<>(blockingEntity, foreground, foreground, false)), CLEAR, CLEAR);
      require(intercepted != null && intercepted.entity() == blockingEntity, "The selected target is hit through another entity");
      TriggerRotationSync rotations = new TriggerRotationSync();
      rotations.movementSent(CONNECTION, PLAYER, new Rot(90.0F, 0.0F, false, false));
      var sent = rotations.rotationFor(CONNECTION, PLAYER);
      Ray oldAim = Ray.aimed(EYE, Vec3.directionFromRotation(sent.pitch(), sent.yaw()), 3.0);
      require(TriggerRaycast.pickAim(aim, oldAim, candidates, CLEAR, CLEAR) == null,
         "Rotation queue synchronization is bypassed by silent aim");
      rotations.movementSent(CONNECTION, PLAYER, new Rot(0.0F, 0.0F, false, false));
      sent = rotations.rotationFor(CONNECTION, PLAYER);
      Ray sentAim = Ray.aimed(EYE, Vec3.directionFromRotation(sent.pitch(), sent.yaw()), 3.0);
      require(TriggerRaycast.pickAim(aim, sentAim, candidates, CLEAR, CLEAR) != null,
         "The normally sent Smooth rotation does not unlock a valid target");
   }

   private static ServerboundPlayerCommandPacket command(Action action) {
      FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
      try {
         buffer.writeVarInt(1);
         buffer.writeEnum(action);
         buffer.writeVarInt(0);
         return ServerboundPlayerCommandPacket.STREAM_CODEC.decode(buffer);
      } finally {
         buffer.release();
      }
   }

   private static Input input(int forward, int strafe, boolean jump, boolean shift, boolean sprint) {
      return new Input(forward > 0, forward < 0, strafe > 0, strafe < 0, jump, shift, sprint);
   }

   private static Vec3 movement(Input input, float yaw) {
      double forward = (input.forward() ? 1 : 0) - (input.backward() ? 1 : 0);
      double strafe = (input.left() ? 1 : 0) - (input.right() ? 1 : 0);
      double radians = Math.toRadians(yaw);
      return new Vec3(strafe * Math.cos(radians) - forward * Math.sin(radians), 0.0,
         forward * Math.cos(radians) + strafe * Math.sin(radians)).normalize();
   }

   private static boolean bit(int value, int bit) { return (value & 1 << bit) != 0; }

   private static void require(boolean condition, String message) {
      assertions++;
      if (!condition) throw new AssertionError(message);
   }
}
