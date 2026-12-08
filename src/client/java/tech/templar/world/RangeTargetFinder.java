package tech.templar.world;
import tech.templar.util.world.Filter;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;

public class RangeTargetFinder extends TargetFinder {
   public RangeTargetFinder range(DoubleSupplier range) {
      this.range = range;
      return this;
   }

   public RangeTargetFinder elytraRange(DoubleSupplier elytraRange) {
      this.elytraRange = elytraRange;
      return this;
   }

   public RangeTargetFinder throughWalls(BooleanSupplier throughWalls) {
      this.throughWalls = throughWalls;
      return this;
   }

   public RangeTargetFinder saveCurrentTarget(BooleanSupplier save) {
      this.saveCurrentTarget = save;
      return this;
   }

   public RangeTargetFinder fovPriority(BooleanSupplier value) {
      this.fovPriority = value;
      return this;
   }

   public RangeTargetFinder elytraHighPriority(BooleanSupplier value) {
      this.elytraHighPriority = value;
      return this;
   }

   public <T extends net.minecraft.world.entity.Entity> RangeTargetFinder filterEntities(Class<T> clazz, Predicate<T> predicate, int priority) {
      this.entityFilters.add(new Filter<>(clazz, predicate, priority));
      return this;
   }
}
