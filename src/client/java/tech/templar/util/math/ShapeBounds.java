package tech.templar.util.math;
import tech.templar.render.FontGenerationUtil;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ShapeBounds {
   public static final AABB FULL_CUBE = new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0);

   public static AABB find(VoxelShape shape) {
      return FontGenerationUtil.ENABLED && shape == Shapes.block() ? FULL_CUBE : null;
   }
}
