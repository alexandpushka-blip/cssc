package tech.templar.util.math;
import tech.templar.util.combat.Action;
import tech.templar.util.world.PlaceData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

public final class BoundsUtil {
   public static AABB bounds(AABB opponent, PlaceData data) {
      if (opponent == null) {
         return null;
      }

      AABB crystal = data != null && data.entity() != null && !data.entity().isRemoved() ? data.entity().getBoundingBox() : null;
      AABB action = data == null ? null : actionBounds(data.action(), data.pos(), data.face(), crystal);
      return action == null ? opponent : opponent.minmax(action);
   }

   public static AABB actionBounds(Action action, BlockPos clicked, Direction face, AABB crystal) {
      if (action == null) {
         return null;
      }

      return switch (action) {
         case BREAK -> clicked == null ? null : new AABB(clicked);
         case OBSIDIAN, CHARGE, ANCHOR, ANCHOR_BOOM, DEFENSIVE -> clicked != null && face != null ? new AABB(clicked.relative(face)) : null;
         case CRYSTAL -> clicked == null
            ? null
            : new AABB(clicked.getX() - 0.5, clicked.getY(), clicked.getZ() - 0.5, clicked.getX() + 1.5, clicked.getY() + 3, clicked.getZ() + 1.5);
         case ATTACK_CRYSTAL -> crystal;
         case AWAITING -> null;
      };
   }
}
