import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import tech.templar.util.player.TriggerRaycast;
import tech.templar.util.player.TriggerRaycast.Candidate;
import tech.templar.util.player.TriggerRaycast.Hit;
import tech.templar.util.player.TriggerRaycast.Ray;
import tech.templar.util.player.TriggerRotationSync;
import tech.templar.util.player.TriggerRotationSync.Rotation;
import tech.templar.util.player.TriggerTiming;

public final class TriggerPacketOrderVerification {
   private static final Vec3 EYE = new Vec3(0.0, 1.62, 0.0);
   private static final double CLEAR = Double.POSITIVE_INFINITY;
   private static final Object CONNECTION = new Object(), PLAYER = new Object(), TARGET = new Object();
   private static final List<Candidate<Object>> FORWARD_TARGET = List.of(candidate(TARGET, 0.0, 2.0));
   private static int assertions;

   public static void main(String[] args) {
      verify();
      System.out.println("PASS: " + assertions + " packet/aim checks; unsent turns blocked; rotation precedes attack; position/status preserve rotation; cancelled sends; reconnect/respawn/correction; target and camera rechecks; cooldown");
   }

   public static void verify() {
      verifyUnsentTurn();
      verifyLatestRotation();
      verifySessionBoundaries();
      verifyPitchAndInvalidState();
      verifyTargetChanges();
   }

   private static void verifyUnsentTurn() {
      Transport transport = new Transport();
      require(!transport.attack(0L), "Fresh state allows an attack before any outgoing rotation");
      transport.send(new Rot(90.0F, 0.0F, true, false), false);
      require(!transport.attack(0L), "A local mouse turn allows an attack before the server-facing rotation changes");
      require(transport.writes.size() == 1, "Aim validation generated an extra movement/attack packet");
      transport.send(new Rot(0.0F, 0.0F, true, false), true);
      require(!transport.attack(50_000_000L), "A cancelled rotation unlocks an attack");
      transport.send(new Pos(0.0, 0.0, 0.1, true, false), false);
      transport.send(new StatusOnly(true, false), false);
      require(!transport.attack(100_000_000L), "A position/status-only packet fabricates the unsent local rotation");
      transport.send(new Rot(0.0F, 0.0F, true, false), false);
      require(transport.attack(150_000_000L), "A normal rotation update never unlocks the valid target");
      require(transport.writes.equals(List.of("Rot", "Pos", "StatusOnly", "Rot", "Attack")),
         "Attack is written before its rotation or a cancelled packet is replayed");
      require(!transport.attack(669_999_999L), "Packet synchronization bypasses the post-hit cooldown");
      require(transport.attack(670_000_000L), "A stationary player requires an unnecessary new rotation for every attack");
   }

   private static void verifyLatestRotation() {
      TriggerRotationSync sync = new TriggerRotationSync();
      sync.movementSent(CONNECTION, PLAYER, new PosRot(0.0, 0.0, 0.0, 0.0F, 0.0F, true, false));
      require(hit(sync, CONNECTION, PLAYER, 0.0F, 0.0F, FORWARD_TARGET, CLEAR) != null,
         "Combined movement/rotation does not unlock the view ray");
      sync.movementSent(CONNECTION, PLAYER, new Pos(0.1, 0.0, 0.0, false, false));
      sync.movementSent(CONNECTION, PLAYER, new StatusOnly(false, false));
      require(hit(sync, CONNECTION, PLAYER, 0.0F, 0.0F, FORWARD_TARGET, CLEAR) != null,
         "Position/status-only movement erases an already sent rotation");
      sync.movementSent(CONNECTION, PLAYER, new Rot(90.0F, 0.0F, false, false));
      require(hit(sync, CONNECTION, PLAYER, 0.0F, 0.0F, FORWARD_TARGET, CLEAR) == null,
         "The previous valid rotation is reused after a different rotation is sent");
      sync.movementSent(CONNECTION, PLAYER, new Rot(360.0F, 0.0F, false, false));
      require(hit(sync, CONNECTION, PLAYER, 0.0F, 0.0F, FORWARD_TARGET, CLEAR) != null,
         "Equivalent yaw across a full turn blocks a true intersection");
      // Tracking has no dependency on module enable/disable, so an existing session is immediately usable.
      require(sync.rotationFor(CONNECTION, PLAYER) != null, "Enabling the module loses previously queued rotation");
   }

   private static void verifySessionBoundaries() {
      TriggerRotationSync sync = new TriggerRotationSync();
      sync.movementSent(CONNECTION, PLAYER, new Rot(0.0F, 0.0F, true, false));
      Object reconnect = new Object(), respawn = new Object();
      require(sync.rotationFor(reconnect, PLAYER) == null, "Reconnected session inherits a previous server's rotation");
      require(sync.rotationFor(CONNECTION, respawn) == null, "Respawned player inherits the former player's rotation");
      sync.movementSent(reconnect, respawn, new Pos(0.0, 0.0, 0.0, true, false));
      require(sync.rotationFor(reconnect, respawn) == null, "First position-only packet fabricates an initial orientation");
      require(sync.rotationFor(CONNECTION, PLAYER) == null, "Old session remains armed after a new player sends movement");
      sync.movementSent(reconnect, respawn, new Rot(0.0F, 0.0F, true, false));
      require(sync.rotationFor(reconnect, respawn) != null, "New player cannot arm after sending its own rotation");
      sync.reset();
      require(sync.rotationFor(reconnect, respawn) == null, "Teleport/correction leaves the pre-correction ray armed");
      sync.movementSent(reconnect, respawn, new StatusOnly(false, false));
      require(sync.rotationFor(reconnect, respawn) == null, "Status-only packet clears a correction barrier");
      sync.movementSent(reconnect, respawn, new PosRot(10.0, 64.0, 10.0, 0.0F, 0.0F, false, false));
      require(sync.rotationFor(reconnect, respawn) != null, "Normal resolved rotation after correction is ignored");
   }

   private static void verifyPitchAndInvalidState() {
      TriggerRotationSync sync = new TriggerRotationSync();
      sync.movementSent(CONNECTION, PLAYER, new Rot(0.0F, 60.0F, true, false));
      require(hit(sync, CONNECTION, PLAYER, 0.0F, 0.0F, FORWARD_TARGET, CLEAR) == null,
         "Sent pitch is ignored while yaw matches");
      for (float yaw : new float[]{Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY}) {
         sync.movementSent(CONNECTION, PLAYER, new Rot(yaw, 0.0F, true, false));
         require(sync.rotationFor(CONNECTION, PLAYER) == null, "Nonfinite yaw leaves attack permission active");
      }
      sync.movementSent(CONNECTION, PLAYER, new Rot(0.0F, Float.NaN, true, false));
      require(sync.rotationFor(CONNECTION, PLAYER) == null, "Nonfinite pitch leaves attack permission active");
      sync.movementSent(CONNECTION, PLAYER, new Rot(0.0F, 120.0F, true, false));
      require(sync.rotationFor(CONNECTION, PLAYER).pitch() == 90.0F, "Outgoing pitch is not resolved like the server");
   }

   private static void verifyTargetChanges() {
      TriggerRotationSync sync = new TriggerRotationSync();
      sync.movementSent(CONNECTION, PLAYER, new Rot(0.0F, 0.0F, true, false));
      require(hit(sync, CONNECTION, PLAYER, 0.0F, 0.0F, List.of(candidate(TARGET, 1.0, 2.0)), CLEAR) == null,
         "Sending rotation retains a target which has since left the ray");
      require(hit(sync, CONNECTION, PLAYER, 0.0F, 0.0F, FORWARD_TARGET, 1.0) == null,
         "The last sent ray ignores a wall which now blocks it");
      Ray current = ray(0.0F, 0.0F);
      Ray cameraAway = ray(90.0F, 0.0F);
      require(TriggerRaycast.pick(current, cameraAway, current, FORWARD_TARGET, CLEAR, CLEAR, CLEAR) == null,
         "A queued rotation bypasses the current visible crosshair check");
      Object nearby = new Object();
      List<Candidate<Object>> targets = List.of(candidate(TARGET, 0.0, 2.0), candidate(nearby, -0.8, 1.4));
      sync.movementSent(CONNECTION, PLAYER, new Rot(25.0F, 0.0F, true, false));
      require(hit(sync, CONNECTION, PLAYER, 0.0F, 0.0F, targets, CLEAR) == null,
         "Sent and local rays hit different players but still permit the attack");
   }

   private static Candidate<Object> candidate(Object entity, double x, double z) {
      AABB box = new AABB(x - 0.3, 0.0, z, x + 0.3, 1.8, z + 0.6);
      return new Candidate<>(entity, box, box, false);
   }

   private static Ray ray(float yaw, float pitch) {
      return Ray.aimed(EYE, Vec3.directionFromRotation(pitch, yaw), 3.0);
   }

   private static Hit<Object> hit(TriggerRotationSync sync, Object connection, Object player, float yaw, float pitch,
                                  List<Candidate<Object>> targets, double sentWall) {
      Rotation sent = sync.rotationFor(connection, player);
      Ray current = ray(yaw, pitch);
      return TriggerRaycast.pick(current, current, sent == null ? null : ray(sent.yaw(), sent.pitch()), targets,
         CLEAR, CLEAR, sentWall);
   }

   private static final class Transport {
      private final TriggerRotationSync sync = new TriggerRotationSync();
      private final TriggerTiming timing = new TriggerTiming();
      private final List<String> writes = new ArrayList<>();

      private void send(ServerboundMovePlayerPacket packet, boolean cancelled) {
         if (cancelled) return;
         this.writes.add(packet.getClass().getSimpleName());
         this.sync.movementSent(CONNECTION, PLAYER, packet);
      }

      private boolean attack(long now) {
         if (!this.timing.ready(now) || hit(this.sync, CONNECTION, PLAYER, 0.0F, 0.0F, FORWARD_TARGET, CLEAR) == null) return false;
         this.writes.add("Attack");
         this.timing.attacked(now, 520L);
         return true;
      }
   }

   private static void require(boolean condition, String message) {
      assertions++;
      if (!condition) throw new AssertionError(message);
   }
}
