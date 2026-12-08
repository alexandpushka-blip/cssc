package tech.templar.world;
import tech.templar.base.module.ClickType;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

public class SpaceOnlyAttackPerperator extends AttackPerperator {
   public SpaceOnlyAttackPerperator spaceOnly(BooleanSupplier spaceOnly) {
      this.spaceOnly = spaceOnly;
      return this;
   }

   public SpaceOnlyAttackPerperator onlyCrits(BooleanSupplier onlyCrits) {
      this.onlyCrits = onlyCrits;
      return this;
   }

   public SpaceOnlyAttackPerperator smartCrits(BooleanSupplier smartCrits) {
      this.smartCrits = smartCrits;
      return this;
   }

   public SpaceOnlyAttackPerperator raycast(BooleanSupplier raycast) {
      this.raycast = raycast;
      return this;
   }

   public SpaceOnlyAttackPerperator randomizeClicks(BooleanSupplier randomizeClicks) {
      this.randomizeClicks = randomizeClicks;
      return this;
   }

   public SpaceOnlyAttackPerperator fov(DoubleSupplier fov) {
      this.fov = fov;
      return this;
   }

   public SpaceOnlyAttackPerperator clickType(Supplier<ClickType> clickType) {
      this.clickType = clickType;
      return this;
   }

   public SpaceOnlyAttackPerperator attackIfEat(BooleanSupplier value) {
      this.attackIfEat = value;
      return this;
   }

   public SpaceOnlyAttackPerperator tpsSync(BooleanSupplier value) {
      this.tpsSync = value;
      return this;
   }

   public SpaceOnlyAttackPerperator attackThroughWalls(BooleanSupplier value) {
      this.attackThroughWalls = value;
      return this;
   }

   public SpaceOnlyAttackPerperator range(DoubleSupplier range) {
      this.range = range;
      return this;
   }
}
