package tech.templar.util.player;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

/** One corrected keyboard frame shared by local physics, sprint-jump, and the movement packet. */
public final class AuraFreeCorrection {
   private static final int[] FORWARD = {1, 1, 0, -1, -1, -1, 0, 1};
   private static final int[] STRAFE = {0, 1, 1, 1, 0, -1, -1, -1};
   private static final float SECTOR_HYSTERESIS = 2.5F;
   private Object player;
   private Object connection;
   private int tick;
   private float yaw;
   private Input corrected;
   private int lastSector = -1;
   private int lastForward;
   private int lastStrafe;

   public AuraFreeCorrection() { }

   public static Input transform(Input input, float viewYaw, float combatYaw) {
      if (!Float.isFinite(viewYaw) || !Float.isFinite(combatYaw)) return input;
      int forward = impulse(input.forward(), input.backward());
      int strafe = impulse(input.left(), input.right());
      return transformed(input, forward == 0 && strafe == 0 ? -1 : nearestSector(angle(forward, strafe, viewYaw, combatYaw)));
   }

   /** Run after both Move passes, before vanilla uses input for sprinting or travel. */
   public Input capture(Object player, Object connection, int tick, Input keys, Vec2 finalMovement,
                        float viewYaw, float combatYaw) {
      if (player == null || connection == null || !Float.isFinite(viewYaw) || !Float.isFinite(combatYaw)) {
         this.clear();
         return keys;
      }
      if (this.matches(player, connection, tick)) return this.corrected;
      if (this.player != player || this.connection != connection) this.clear();
      int forward = sign(finalMovement.y), strafe = sign(finalMovement.x);
      int sector = -1;
      if (forward != 0 || strafe != 0) {
         float angle = angle(forward, strafe, viewYaw, combatYaw);
         sector = nearestSector(angle);
         if (this.lastSector >= 0 && forward == this.lastForward && strafe == this.lastStrafe
            && Math.abs(Mth.wrapDegrees(angle - this.lastSector * 45.0F)) <= 22.5F + SECTOR_HYSTERESIS) {
            sector = this.lastSector;
         }
      }
      this.player = player;
      this.connection = connection;
      this.tick = tick;
      this.yaw = combatYaw;
      this.lastSector = sector;
      this.lastForward = forward;
      this.lastStrafe = strafe;
      this.corrected = transformed(keys, sector);
      return this.corrected;
   }

   public float yaw(Object player, Object connection, int tick, float fallback) {
      return this.matches(player, connection, tick) ? this.yaw : fallback;
   }

   public static Vec2 movement(Input input) {
      return new Vec2(impulse(input.left(), input.right()), impulse(input.forward(), input.backward())).normalized();
   }

   public void clear() {
      this.player = this.connection = null;
      this.corrected = null;
      this.lastSector = -1;
      this.lastForward = this.lastStrafe = 0;
   }

   private boolean matches(Object player, Object connection, int tick) {
      return this.corrected != null && this.player == player && this.connection == connection && this.tick == tick;
   }

   private static float angle(int forward, int strafe, float viewYaw, float combatYaw) {
      return Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(strafe, forward)) + Mth.wrapDegrees(combatYaw - viewYaw));
   }

   private static int nearestSector(float angle) { return Math.floorMod(Math.round(angle / 45.0F), 8); }
   private static int impulse(boolean positive, boolean negative) { return (positive ? 1 : 0) - (negative ? 1 : 0); }
   private static int sign(float value) { return Float.isFinite(value) ? value > 0.0F ? 1 : value < 0.0F ? -1 : 0 : 0; }

   private static Input transformed(Input source, int sector) {
      int forward = sector < 0 ? 0 : FORWARD[sector], strafe = sector < 0 ? 0 : STRAFE[sector];
      return new Input(forward > 0, forward < 0, strafe > 0, strafe < 0, source.jump(), source.shift(),
         source.sprint() && forward > 0 && !source.shift());
   }
}
