import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemUseAnimation;
import tech.templar.util.player.TriggerAttackRules;
import tech.templar.util.player.TriggerAttackRules.Environment;
import tech.templar.util.player.TriggerAttackRules.TargetSelection;
import tech.templar.util.player.TriggerAttackRules.Window;
import tech.templar.util.player.TriggerTiming;

public final class TriggerBotVerification {
   private static final long MS = 1_000_000L;
   private static final Environment AIR = environment(-1);
   private static final Environment GROUND = environment(0);
   private static final Environment LAVA = environment(2);

   public static void main(String[] args) {
      verify();
      System.out.println("PASS: block range and exact camera/player rays; six target filters (all 64 selections); jump-held crits; eating/drinking toggle; crit modes; air/lava descent >=0.01; charge >85%/100%; 1 tick preparation; 2-4 input ticks; movement acknowledgement; 520-580ms cooldown; falling mace >=1.5 blocks/250ms; hotbar axe attack/restore");
   }

   public static void verify() {
      TriggerRaycastVerification.verify();
      TriggerPacketOrderVerification.verify();
      verifyWindows();
      verifyJumpCrits();
      verifyEating();
      verifyTargets();
      verifyDescent();
      verifySprintReset();
      verifyCooldown();
      TriggerEquipmentVerification.verify();
   }

   private static void verifyJumpCrits() {
      for (boolean smart : new boolean[]{false, true}) {
         for (boolean enabled : new boolean[]{false, true}) {
            for (boolean jumpHeld : new boolean[]{false, true}) {
               for (int context = -1; context <= 8; context++) {
                  Environment environment = environment(context);
                  for (boolean fallen : new boolean[]{false, true}) {
                     for (double speed : new double[]{-0.1, 0.0, 0.1}) {
                        for (float charge : new float[]{0.85F, 0.86F, 0.999F, 1.0F}) {
                           Window actual = TriggerAttackRules.window(smart, enabled, jumpHeld, environment, fallen, speed, charge);
                           if (!enabled || !jumpHeld) {
                              require(actual == window(smart, environment, fallen, speed, charge),
                                 "Released/disabled jump setting changes the selected attack mode");
                           } else {
                              require(actual == window(false, environment, fallen, speed, charge),
                                 "Held jump permits an attack outside the strict critical window");
                           }
                        }
                     }
                  }
               }
            }
         }
      }
      require(TriggerAttackRules.window(true, true, true, GROUND, false, 0.0, 1.0F) == Window.NONE,
         "Smart crits attack on the ground while jump is held");
      require(TriggerAttackRules.window(true, true, false, GROUND, false, 0.0, 1.0F) == Window.NORMAL,
         "Releasing jump never restores ordinary smart hits");
      require(TriggerAttackRules.window(true, true, true, AIR, true, -0.1, 0.86F) == Window.FALLING,
         "Held jump blocks a charged critical fall");
      require(TriggerAttackRules.window(true, true, true, LAVA, true, -0.1, 1.0F) == Window.NONE,
         "Held jump labels a lava hit as a true crit");
   }

   private static void verifyEating() {
      for (boolean noEating : new boolean[]{false, true}) {
         for (boolean usePressed : new boolean[]{false, true}) {
            require(TriggerAttackRules.allowsItemUse(noEating, false, false, ItemUseAnimation.NONE),
               "Eating toggle prevents idle attacks");
            for (ItemUseAnimation animation : ItemUseAnimation.values()) {
               boolean allowed = TriggerAttackRules.allowsItemUse(noEating, true, usePressed, animation);
               if (animation == ItemUseAnimation.EAT || animation == ItemUseAnimation.DRINK) {
                  require(allowed == !noEating, "Eating/drinking toggle is bypassed by the general item-use guard");
               } else {
                  require(!allowed, "Eating toggle permits attacks while using another kind of item");
               }
            }
         }
      }
      require(!TriggerAttackRules.allowsItemUse(false, false, true, ItemUseAnimation.EAT),
         "Pending right-click use is treated as an active food animation");
      TriggerTiming timing = new TriggerTiming();
      Object target = new Object();
       timing.attacked(0L, 580L);
       timing.beginReset(target, 0, 4);
       timing.inputTick(1);
      timing.cancelReset();
       require(!timing.releasing() && !timing.ready(579 * MS),
         "Pausing to eat leaves movement suppressed or clears the post-hit timer");
       require(timing.ready(580 * MS), "Post-hit timer stops advancing while eating");
   }

   private static void verifyTargets() {
      require(Enemy.class.isAssignableFrom(Zombie.class), "Zombie is not recognized as a hostile mob");
      require(Enemy.class.isAssignableFrom(Drowned.class), "Drowned is not recognized as a hostile mob");
      for (Class<?> peaceful : new Class<?>[]{Villager.class, Cow.class, Chicken.class}) {
         require(Mob.class.isAssignableFrom(peaceful) && !Enemy.class.isAssignableFrom(peaceful),
            "Peaceful mob is not recognized: " + peaceful.getSimpleName());
      }
      for (int mask = 0; mask < 64; mask++) {
         TargetSelection selection = new TargetSelection(enabled(mask, 0), enabled(mask, 1), enabled(mask, 2),
            enabled(mask, 3), enabled(mask, 4), enabled(mask, 5));
         require(selection.allowsMob(true) == enabled(mask, 0), "Hostile mob selection overlaps peaceful mobs");
         require(selection.allowsMob(false) == enabled(mask, 1), "Villager/animal selection overlaps hostile mobs");
         require(selection.allowsPlayer(false, false, false) == enabled(mask, 2), "Armored player selection is ignored");
         require(selection.allowsPlayer(false, false, true) == enabled(mask, 2), "Armored invisible player is classified as naked");
         require(selection.allowsPlayer(false, true, false) == enabled(mask, 3), "Players bypass the separate naked-player filter");
         require(selection.allowsPlayer(false, true, true) == enabled(mask, 4), "Naked/players bypass the invisible-naked filter");
         for (boolean naked : new boolean[]{false, true}) {
            for (boolean invisible : new boolean[]{false, true}) {
               require(selection.allowsPlayer(true, naked, invisible) == enabled(mask, 5),
                  "Friend selection is bypassed or depends on another player category");
            }
         }
      }
   }

   private static boolean enabled(int mask, int bit) {
      return (mask & 1 << bit) != 0;
   }

   private static void verifyWindows() {
      for (boolean smart : new boolean[]{false, true}) {
         require(window(smart, AIR, true, -0.1, 0.85F) == Window.NONE, "Exactly 85% allows a falling hit");
         require(window(smart, AIR, true, -0.1, 0.851F) == Window.FALLING, "A charged fall is ignored");
         require(window(smart, AIR, false, -0.1, 1.0F) == Window.NONE, "Fall shorter than 0.01 allows a hit");
         require(window(smart, AIR, true, 0.1, 1.0F) == Window.NONE, "Ascent inherits the last fall");
         require(window(smart, AIR, true, 0.0, 1.0F) == Window.NONE, "A stationary airborne player is attacked");
      }
      // ground, water, lava ascent, elytra, vines/ladders, cobweb, any vehicle, flight
      for (int context = 0; context <= 7; context++) {
         Environment environment = environment(context);
         require(window(false, environment, true, 0.1, 1.0F) == Window.NONE,
            "Crit-only mode attacks in an impossible crit context " + context);
         require(window(true, environment, false, 0.1, 0.999F) == Window.NONE,
            "Normal hit bypasses full weapon charge in context " + context);
         require(window(true, environment, false, 0.1, 1.0F) == Window.NORMAL,
            "Smart crits omit a normal-hit context " + context);
         if (context != 2) {
            require(window(true, environment, true, -0.1, 0.86F) == Window.NONE,
               "Downward movement in a special context incorrectly uses the falling threshold " + context);
            require(window(true, environment, true, -0.1, 1.0F) == Window.NORMAL,
               "Special context incorrectly resets sprint " + context);
         }
      }
      require(window(false, LAVA, true, -0.1, 1.0F) == Window.NONE, "Crit-only attacks in lava");
      require(window(true, LAVA, true, -0.1, 0.86F) == Window.FALLING, "Downward lava uses full charge");
      require(window(true, LAVA, false, -0.1, 1.0F) == Window.NONE, "Tiny descent in lava bypasses minimum distance");
      require(window(true, LAVA, true, 0.1, 0.86F) == Window.NONE, "Lava ascent uses the falling charge threshold");
      require(window(true, LAVA, false, 0.0, 1.0F) == Window.NORMAL, "Stationary lava cannot attack at full charge");
      Environment blindAir = environment(8);
      require(window(false, blindAir, true, -0.1, 1.0F) == Window.NONE, "Blindness produces a crit-only hit");
   }

   private static void verifyDescent() {
      TriggerAttackRules.FallTracker fall = new TriggerAttackRules.FallTracker();
      require(!fall.update(64.0, 0.0, -0.02, true), "A negative velocity alone counts as a fall");
      require(!fall.update(63.991, 0.0, -0.02, true), "0.009 lava descent counts as 0.01");
      require(fall.update(63.989, 0.0, -0.02, true), "Lava reset of fallDistance prevents a measured fall");
      require(!fall.update(64.0, 10.0, 0.1, true), "Rising lava inherits a previous falling distance");
      require(!fall.update(63.995, 0.0, -0.01, true), "New descent inherits a previous apex");
      require(!fall.update(63.0, 5.0, -0.01, false), "Water/web/ladder/ground is treated as free fall");
      require(!fall.update(62.999, 0.0, -0.01, true), "Leaving a special context inherits its falling distance");
      fall.reset();
      require(fall.update(10.0, 0.01, -0.1, true), "Exactly 0.01 vanilla fall is rejected");
      require(!fall.update(10.0, 0.009, -0.1, true), "Subminimum vanilla fall is accepted");
   }

   private static void verifySprintReset() {
      Object target = new Object(), other = new Object();
       for (int startTick : new int[]{0, 100, Integer.MAX_VALUE}) {
          for (int ticks = 2; ticks <= 4; ticks++) {
             TriggerTiming timing = new TriggerTiming();
             timing.beginReset(target, startTick, ticks);
             require(!timing.canAttackReset(target), "Pending sprint reset allows an immediate attack");
             for (int frame = 0; frame < 20; frame++) {
                require(!timing.inputTick(startTick), "Forward is released before one game tick passes");
             }
             require(timing.inputTick(startTick + 1), "Forward is not released one game tick after preparation starts");
            require(!timing.canAttackReset(target), "Input mutation alone bypasses the outgoing movement acknowledgement");
            timing.movementSent(false, true);
            require(!timing.canAttackReset(target), "Forward is still pressed at the attack");
            timing.movementSent(true, false);
            require(!timing.canAttackReset(target), "Sprint is still active at the attack");
            timing.movementSent(true, true);
            require(timing.canAttackReset(target), "Released forward plus stopped sprint never permits an attack");
            require(!timing.canAttackReset(other), "A new target inherits an old sprint reset");
             timing.attacked(50 * MS, 560L);
            require(!timing.canAttackReset(target), "Two attacks use the same reset sequence");
            for (int elapsed = 0; elapsed < ticks; elapsed++) {
                require(timing.inputTick(startTick + 1 + elapsed),
                   "Input restored before the requested 2-4 complete ticks");
             }
             require(!timing.inputTick(startTick + 1 + ticks), "Forward remains released after its deadline");
            require(!timing.releasing() && !timing.resetting(), "Finished reset remains active");
             require(!timing.ready((50L + ticks * 50L) * MS), "Restoring input erases the post-hit cooldown");
         }
      }
      TriggerTiming timing = new TriggerTiming();
       timing.beginReset(target, 0, 4);
       timing.inputTick(1);
      timing.cancelReset();
      require(!timing.releasing() && !timing.canAttackReset(target), "Lost target/menu/weapon change leaves forward suppressed");
      // Without running forward the module never begins a reset; walking and standing remain unrestricted.
       require(!timing.inputTick(2), "Idle timing changes walking input");
   }

   private static void verifyCooldown() {
       for (long cooldown = 520L; cooldown <= 580L; cooldown++) {
         for (long start : new long[]{0L, -1000 * MS}) {
            TriggerTiming timing = new TriggerTiming();
            require(timing.ready(start), "First fully charged hit has a legacy reaction delay");
            timing.attacked(start, cooldown);
            require(!timing.ready(start + cooldown * MS - 1L), "Cooldown expires too early");
            timing.cancelReset();
            require(!timing.ready(start + cooldown * MS - 1L), "Cancelling aim bypasses cooldown");
            require(timing.ready(start + cooldown * MS), "Cooldown exceeds its sampled duration");
         }
         for (int fps : new int[]{30, 60, 144, 240}) {
            TriggerTiming timing = new TriggerTiming();
            timing.attacked(0L, cooldown);
            long first = -1L;
            for (int frame = 1; frame <= fps; frame++) {
               long now = frame * 1_000_000_000L / fps;
               if (timing.ready(now)) { first = now; break; }
            }
            require(first >= cooldown * MS && first - cooldown * MS <= 1_000_000_000L / fps,
               "Post-hit cooldown depends on FPS " + fps);
       }
       TriggerTiming timing = new TriggerTiming();
       timing.attacked(0L, 600L);
       require(!timing.ready(580 * MS - 1L) && timing.ready(580 * MS), "Cooldown still permits an old 600ms upper bound");
       timing.attacked(0L, 500L);
       require(!timing.ready(520 * MS - 1L) && timing.ready(520 * MS), "Cooldown falls below 520ms");
   }
   }

   private static Environment environment(int flag) {
      return new Environment(flag == 0, flag == 1, flag == 2, flag == 3, flag == 4,
         flag == 5, flag == 6, flag == 7, flag == 8);
   }

   private static Window window(boolean smart, Environment environment, boolean fallen, double speed, float charge) {
      return TriggerAttackRules.window(smart, false, false, environment, fallen, speed, charge);
   }

   private static void require(boolean condition, String message) {
      if (!condition) throw new AssertionError(message);
   }
}
