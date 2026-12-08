package tech.templar.util.world;
import tech.templar.world.FindBestReachableFaceUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class InteractionInspector {
   public static final double CURSOR_EPSILON = Math.ulp(1.0F);

   public static String inspect(Player player, BlockPos support, Best interaction, boolean supportConfirmed, boolean rotationReady) {
      if (player != null && support != null && interaction != null) {
         BlockState state = player.level().getBlockState(support);
         Vec3 eye = player.getEyePosition(1.0F);
         Vec3 point = interaction.point();
         Vec3 cursor = point.subtract(support.getX(), support.getY(), support.getZ());
         double nearestDistance = distanceToUnitCube(eye, support);
         double attributedReach = player.blockInteractionRange();
         boolean airLiquid = state.isAir() || !state.getFluidState().isEmpty() || !supportConfirmed;
         boolean far = nearestDistance > attributedReach;
         boolean hiddenFace = !FindBestReachableFaceUtil.isFaceFacingPoint(support, interaction.face(), eye);
         boolean fabricated = cursor.x < -CURSOR_EPSILON
            || cursor.y < -CURSOR_EPSILON
            || cursor.z < -CURSOR_EPSILON
            || cursor.x > 1.0 + CURSOR_EPSILON
            || cursor.y > 1.0 + CURSOR_EPSILON
            || cursor.z > 1.0 + CURSOR_EPSILON;
         List<String> risks = new ArrayList<>();
         if (airLiquid) {
            risks.add("AirLiquidPlace");
         }

         if (far) {
            risks.add("FarPlace");
         }

         if (!rotationReady) {
            risks.add("RotationPlace");
         }

         if (hiddenFace) {
            risks.add("PositionPlace");
         }

         if (fabricated) {
            risks.add("FabricatedPlace");
         }

         return "source=local_Grim-2.0,predictedRisks="
            + (risks.isEmpty() ? "none" : risks)
            + ",AirLiquidPlace="
            + verdict(airLiquid)
            + "(state="
            + state.getBlock()
            + ",confirmed="
            + supportConfirmed
            + "),FarPlace="
            + verdict(far)
            + "(min="
            + format(nearestDistance)
            + ",attribute="
            + format(attributedReach)
            + "),RotationPlace="
            + verdict(!rotationReady)
            + ",PositionPlace="
            + verdict(hiddenFace)
            + ",FabricatedPlace="
            + verdict(fabricated)
            + "(cursor="
            + format(cursor.x)
            + ","
            + format(cursor.y)
            + ","
            + format(cursor.z)
            + "),DuplicateRotPlace=history_only,MultiPlace=single_action_budget";
      } else {
         return "unavailable";
      }
   }

   public static double distanceToUnitCube(Vec3 point, BlockPos pos) {
      double x = Math.clamp(point.x, pos.getX(), pos.getX() + 1.0);
      double y = Math.clamp(point.y, pos.getY(), pos.getY() + 1.0);
      double z = Math.clamp(point.z, pos.getZ(), pos.getZ() + 1.0);
      return point.distanceTo(new Vec3(x, y, z));
   }

   public static String verdict(boolean risk) {
      return risk ? "RISK" : "PASS";
   }

   public static String format(double value) {
      return String.format(Locale.ROOT, "%.4f", value);
   }
}
