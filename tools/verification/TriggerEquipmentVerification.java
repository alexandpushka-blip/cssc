import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import tech.templar.util.player.TriggerAttackRules;
import tech.templar.util.player.TriggerAttackRules.Environment;
import tech.templar.util.player.TriggerAttackRules.Window;
import tech.templar.util.player.TriggerShieldBreak;
import tech.templar.util.player.TriggerTiming;

public final class TriggerEquipmentVerification {
   private static final long MS = 1_000_000L;
   private static final Environment AIR = environment(-1);

   public static void verify() {
      verifyMaceWindows();
      verifyMaceCooldown();
      verifyHotbarSelection();
      verifyShieldAttack();
   }

   private static void verifyMaceWindows() {
      for (boolean smart : new boolean[]{false, true}) {
         for (boolean jumpHeld : new boolean[]{false, true}) {
            for (float charge : new float[]{0.0F, 0.85F, 1.0F}) {
               for (double distance : new double[]{1.5, Math.nextUp(1.5), 10.0}) {
                  require(TriggerAttackRules.window(smart, true, jumpHeld, AIR, true, -0.1, charge, true, distance)
                     == Window.SMASH, "Falling mace waits for normal weapon charge or misses the 1.5-block boundary");
               }
               require(TriggerAttackRules.window(smart, true, jumpHeld, AIR, true, -0.1, charge, true, Math.nextDown(1.5))
                  == TriggerAttackRules.window(smart, true, jumpHeld, AIR, true, -0.1, charge),
                  "Mace uses smash rules below 1.5 blocks");
               require(TriggerAttackRules.window(smart, true, jumpHeld, AIR, true, -0.1, charge, false, 10.0)
                  == TriggerAttackRules.window(smart, true, jumpHeld, AIR, true, -0.1, charge),
                  "Another weapon inherits the mace rules");
            }
         }
      }
      for (double speed : new double[]{0.0, 0.1}) {
         require(TriggerAttackRules.window(true, false, false, AIR, true, speed, 0.0F, true, 10.0) == Window.NONE,
            "Mace smash remains active at the apex or while rising");
      }
      for (int context : new int[]{0, 1, 3, 4, 5, 6, 7}) {
         require(TriggerAttackRules.window(true, false, false, environment(context), true, -0.1, 0.0F, true, 10.0)
            == Window.NONE, "Ground/water/gliding/climbing/web/riding/flight activates a mace smash");
      }
      require(TriggerAttackRules.window(true, false, false, AIR, true, -0.1, 0.0F, true, 0.0) == Window.NONE,
         "A previous fall survives the vanilla fallDistance reset after a mace hit");
   }

   private static void verifyMaceCooldown() {
      for (long normal = 520L; normal <= 580L; normal++) {
         TriggerTiming timing = new TriggerTiming();
         require(timing.ready(0L, true), "First mace hit has an extra initial delay");
         timing.attacked(0L, normal);
         require(!timing.ready(250 * MS - 1L, true), "Mace cooldown expires before 250ms");
         require(timing.ready(250 * MS, true), "Mace cooldown exceeds 250ms");
         require(!timing.ready(250 * MS, false), "Landing or switching away from the mace retains its shorter cooldown");
         timing.cancelReset();
         require(!timing.ready(249 * MS, true), "Cancelling a reset erases the mace cooldown");
         require(!timing.ready(normal * MS - 1L), "Mace readiness shortens the stored normal cooldown");
         require(timing.ready(normal * MS), "Normal cooldown never resumes after the mace window");
         timing.attacked(250 * MS, normal);
         require(!timing.ready(500 * MS - 1L, true) && timing.ready(500 * MS, true),
            "Consecutive mace hits bypass the post-hit timer");
         require(!timing.ready(500 * MS), "A completed mace hit leaves the ground cooldown shortened");
      }
      for (int fps : new int[]{30, 60, 144, 240}) {
         TriggerTiming timing = new TriggerTiming();
         timing.attacked(0L, 580L);
         long first = -1L;
         for (int frame = 1; frame <= fps; frame++) {
            long now = frame * 1_000_000_000L / fps;
            if (timing.ready(now, true)) { first = now; break; }
         }
         require(first >= 250 * MS && first - 250 * MS <= 1_000_000_000L / fps,
            "Mace cooldown depends on render rate");
      }
   }

   private static void verifyHotbarSelection() {
      for (int axe = 0; axe < 9; axe++) {
         final int available = axe;
         require(TriggerShieldBreak.findAxeSlot(4, slot -> slot == available) == axe,
            "An axe in a hotbar slot is missed");
      }
      require(TriggerShieldBreak.findAxeSlot(8, slot -> slot == 1 || slot == 8) == 8,
         "An already selected axe causes an unnecessary swap");
      require(TriggerShieldBreak.findAxeSlot(0, slot -> {
         require(slot >= 0 && slot < 9, "Shield break searches outside the hotbar");
         return false;
      }) == -1, "An absent axe is replaced with an unrelated item");
   }

   private static void verifyShieldAttack() {
      for (int previous = 0; previous < 9; previous++) {
         for (int axe = 0; axe < 9; axe++) {
            final int original = previous, weapon = axe;
            int[] selected = {original};
            List<Object> writes = new ArrayList<>();
            require(TriggerShieldBreak.attack(original, weapon, slot -> {
               selected[0] = slot;
               writes.add(new ServerboundSetCarriedItemPacket(slot));
            }, () -> {
               require(selected[0] == weapon, "The attack uses the original item instead of the axe");
               writes.add(new ServerboundAttackPacket(42));
               return true;
            }), "A valid axe attack is discarded");
            require(selected[0] == original, "Shield break does not restore the original held slot");
            if (original == weapon) {
               require(writes.size() == 1 && writes.getFirst() instanceof ServerboundAttackPacket,
                  "An axe already held generates redundant slot packets");
            } else {
               require(writes.size() == 3
                  && writes.get(0) instanceof ServerboundSetCarriedItemPacket select && select.getSlot() == weapon
                  && writes.get(1) instanceof ServerboundAttackPacket attack && attack.entityId() == 42
                  && writes.get(2) instanceof ServerboundSetCarriedItemPacket restore && restore.getSlot() == original,
                  "The axe selection, click, and restoration are sent in the wrong order");
            }
         }
      }
      List<Integer> selections = new ArrayList<>();
      require(!TriggerShieldBreak.attack(2, 7, selections::add, () -> false)
         && selections.equals(List.of(7, 2)), "A cancelled/lost-target attack leaves the axe selected");
      selections.clear();
      RuntimeException failure = new RuntimeException("Simulated attack failure");
      try {
         TriggerShieldBreak.attack(2, 7, selections::add, () -> { throw failure; });
         throw new AssertionError("Attack exception was swallowed");
      } catch (RuntimeException expected) {
         require(expected == failure && selections.equals(List.of(7, 2)),
            "An attack exception skips slot restoration");
      }
      for (int invalid : new int[]{-1, 9, 20}) {
         require(!TriggerShieldBreak.attack(2, invalid, slot -> { throw new AssertionError("Invalid slot selected"); },
            () -> { throw new AssertionError("Attack sent without a hotbar axe"); }),
            "Shield break accepts an absent/inventory-only axe");
      }
   }

   private static Environment environment(int flag) {
      return new Environment(flag == 0, flag == 1, flag == 2, flag == 3, flag == 4,
         flag == 5, flag == 6, flag == 7, flag == 8);
   }

   private static void require(boolean condition, String message) {
      if (!condition) throw new AssertionError(message);
   }
}
