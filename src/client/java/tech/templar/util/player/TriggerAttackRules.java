package tech.templar.util.player;

import net.minecraft.world.item.ItemUseAnimation;

/** Attack windows are independent of render rate and of the sprint reset sequence. */
public final class TriggerAttackRules {
   public static final double MIN_FALL_DISTANCE = 0.01;
   public static final double MACE_FALL_DISTANCE = 1.5;

   private TriggerAttackRules() { }

   public enum Window { NONE, NORMAL, FALLING, SMASH }

   /** Player categories are independent; friendship takes precedence over armor/invisibility. */
   public record TargetSelection(boolean mobs, boolean peaceful, boolean players, boolean naked,
                                 boolean invisibleNaked, boolean friends) {
      public boolean allowsPlayer(boolean friend, boolean unarmored, boolean invisible) {
         if (friend) return this.friends;
         if (unarmored) return invisible ? this.invisibleNaked : this.naked;
         return this.players;
      }

      public boolean allowsMob(boolean hostile) {
         return hostile ? this.mobs : this.peaceful;
      }
   }

   public record Environment(boolean grounded, boolean water, boolean lava, boolean gliding,
                             boolean climbing, boolean web, boolean riding, boolean flying, boolean blind) {
      public boolean allowsFall() {
         return !this.grounded && !this.water && !this.gliding && !this.climbing
            && !this.web && !this.riding && !this.flying;
      }

      public boolean allowsNormal() {
         return this.grounded || this.water || this.lava || this.gliding || this.climbing
            || this.web || this.riding || this.flying;
      }
   }

   public static Window window(boolean smart, boolean critsOnJump, boolean jumpHeld,
                               Environment environment, boolean fallen,
                               double verticalSpeed, float charge, boolean mace, double fallDistance) {
      if (mace && environment.allowsFall() && verticalSpeed < 0.0 && fallDistance >= MACE_FALL_DISTANCE) {
         return Window.SMASH;
      }
      return window(smart, critsOnJump, jumpHeld, environment, fallen, verticalSpeed, charge);
   }

   public static Window window(boolean smart, boolean critsOnJump, boolean jumpHeld,
                                Environment environment, boolean fallen,
                                double verticalSpeed, float charge) {
      if (critsOnJump && jumpHeld) smart = false;
      if (environment.allowsFall() && verticalSpeed < 0.0) {
         if (!fallen || !smart && (environment.lava() || environment.blind())) return Window.NONE;
         return charge > 0.85F ? Window.FALLING : Window.NONE;
      }
      // Vanilla clamps charge to 1.0: a fully charged normal hit uses >= 100%.
       return smart && environment.allowsNormal() && charge >= 1.0F ? Window.NORMAL : Window.NONE;
   }

   public static boolean allowsItemUse(boolean noEating, boolean usingItem, boolean usePressed, ItemUseAnimation animation) {
      if (!usingItem) return !usePressed;
      return !noEating && (animation == ItemUseAnimation.EAT || animation == ItemUseAnimation.DRINK);
   }

   /** Lava resets vanilla fallDistance, so also measure actual descent from the last apex. */
   public static final class FallTracker {
      private boolean tracking;
      private double apex;

      public boolean update(double y, double vanillaDistance, double verticalSpeed, boolean allowed) {
         if (!allowed) {
            this.reset();
            return false;
         }
         if (!this.tracking || verticalSpeed >= 0.0) {
            this.apex = y;
            this.tracking = true;
         }
         this.apex = Math.max(this.apex, y);
         return verticalSpeed < 0.0 && Math.max(vanillaDistance, this.apex - y) >= MIN_FALL_DISTANCE;
      }

      public void reset() {
         this.tracking = false;
      }
   }
}
