package tech.templar.world;

import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public record Path(List<AABB> boxes, double confidence, double driftPerTick) {

   public AABB bounds() {
      AABB result = this.boxes.getFirst();

      for (int index = 1; index < this.boxes.size(); index++) {
         result = result.minmax(this.boxes.get(index));
      }

      return result;
   }

   public AABB boxAt(double tick) {
      double clamped = Mth.clamp(tick, 0.0, this.boxes.size() - 1.0);
      int first = (int)Math.floor(clamped);
      int second = Math.min(this.boxes.size() - 1, first + 1);
      double delta = clamped - first;
      AABB a = this.boxes.get(first);
      AABB b = this.boxes.get(second);
      return new AABB(
         Mth.lerp(delta, a.minX, b.minX),
         Mth.lerp(delta, a.minY, b.minY),
         Mth.lerp(delta, a.minZ, b.minZ),
         Mth.lerp(delta, a.maxX, b.maxX),
         Mth.lerp(delta, a.maxY, b.maxY),
         Mth.lerp(delta, a.maxZ, b.maxZ)
      );
   }
}
