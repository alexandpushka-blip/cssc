package tech.templar.util.player;

/** A post-hit cooldown plus a sprint reset acknowledged by real input/movement ticks. */
public final class TriggerTiming {
   public static final long MILLIS = 1_000_000L;
   public static final long MACE_COOLDOWN_MS = 250L;
   private boolean coolingDown;
   private long lastAttack;
   private long cooldown;
   private Object resetTarget;
   private int resetStartedTick;
   private int releaseTicks;
   private int firstReleaseTick;
   private boolean releasing;
   private boolean releaseSent;
   private boolean resetAttacked;

   public boolean ready(long now) {
      return this.ready(now, false);
   }

   /** The shorter interval applies only while the current attack is a falling mace smash. */
   public boolean ready(long now, boolean maceSmash) {
      return !this.coolingDown || now - this.lastAttack >= (maceSmash ? MACE_COOLDOWN_MS * MILLIS : this.cooldown);
   }

   public void attacked(long now, long cooldownMillis) {
      this.coolingDown = true;
      this.lastAttack = now;
      this.cooldown = Math.clamp(cooldownMillis, 520L, 580L) * MILLIS;
      if (this.resetTarget != null) this.resetAttacked = true;
   }

   public void beginReset(Object target, int tick, int ticks) {
      this.cancelReset();
      this.resetTarget = target;
      this.resetStartedTick = tick;
      this.releaseTicks = Math.clamp(ticks, 2, 4);
   }

   /** Called once per keyboard input tick, never from the render/update loop. */
   public boolean inputTick(int tick) {
      if (this.resetTarget == null) return false;
      if (!this.releasing) {
         if (tick - this.resetStartedTick < 1) return false;
         this.releasing = true;
         this.firstReleaseTick = tick;
      }
      if (tick - this.firstReleaseTick >= this.releaseTicks) {
         this.cancelReset();
         return false;
      }
      return true;
   }

   public void movementSent(boolean forwardReleased, boolean sprintStopped) {
      if (this.releasing) this.releaseSent = forwardReleased && sprintStopped;
   }

   public boolean canAttackReset(Object target) {
      return target == this.resetTarget && this.releasing && this.releaseSent && !this.resetAttacked;
   }

   public boolean resetting() { return this.resetTarget != null; }
   public boolean releasing() { return this.releasing; }
   public boolean resetAttacked() { return this.resetAttacked; }
   public boolean targets(Object target) { return this.resetTarget == target; }

   /** Cancelling aim or releasing input must not erase the cooldown after an earlier hit. */
   public void cancelReset() {
      this.resetTarget = null;
      this.releasing = false;
      this.releaseSent = false;
      this.resetAttacked = false;
   }

   public void reset() {
      this.cancelReset();
      this.coolingDown = false;
   }
}
