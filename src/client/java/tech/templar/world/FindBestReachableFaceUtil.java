package tech.templar.world;
import tech.templar.util.math.CalculateFovUtil;
import tech.templar.util.world.Best;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class FindBestReachableFaceUtil {
   public static final double FACE_INSET = 0.02;
   public static final double EPSILON = 1.0E-7;
   public static final double REACH_MARGIN = 0.01;
   public static final double MIN_INCIDENCE = 1.0E-4;
   public static final double INCIDENCE_WEIGHT = 0.18;
   public static final double EDGE_WEIGHT = 0.04;
   public static final Direction[] DIRECTIONS = Direction.values();

   public static Best findBestReachableFace(BlockPos pos, Player player, double reach) {
      if (pos != null && player != null && player.level() != null && !(reach <= 0.0)) {
         Best best = null;

         for (Direction face : DIRECTIONS) {
            Best candidate = findReachableFace(pos, face, player, reach);
            if (candidate != null && (best == null || candidate.score() < best.score())) {
               best = candidate;
            }
         }

         return best;
      } else {
         return null;
      }
   }

   public static Best findReachableFace(BlockPos pos, Direction face, Player player, double reach) {
      if (pos != null && face != null && player != null && player.level() != null && !(reach <= 0.0)) {
         Vec3 eye = player.getEyePosition(1.0F);
         if (!isFaceFacingPoint(pos, face, eye)) {
            return null;
         }

         Vec3 nearest = getNearestFacePoint(pos, face, eye);
         Vec3 center = getFaceCenter(pos, face);
         Vec3 middle = nearest.add(center).scale(0.5);
         Best best = evaluate(pos, face, nearest, eye, player, reach);
         best = chooseBetter(best, evaluate(pos, face, middle, eye, player, reach));
         return chooseBetter(best, evaluate(pos, face, center, eye, player, reach));
      } else {
         return null;
      }
   }

   public static boolean isFaceFacingPoint(BlockPos pos, Direction face, Vec3 point) {
      if (pos != null && face != null && point != null) {
         Vec3 center = getFaceCenter(pos, face);
         double outwardDistance = (point.x - center.x) * face.getStepX() + (point.y - center.y) * face.getStepY() + (point.z - center.z) * face.getStepZ();
         return outwardDistance > 1.0E-7;
      } else {
         return false;
      }
   }

   public static Vec3 getNearestFacePoint(BlockPos pos, Direction face, Vec3 point) {
      double x = Mth.clamp(point.x, pos.getX() + 0.02, pos.getX() + 1.0 - 0.02);
      double y = Mth.clamp(point.y, pos.getY() + 0.02, pos.getY() + 1.0 - 0.02);
      double z = Mth.clamp(point.z, pos.getZ() + 0.02, pos.getZ() + 1.0 - 0.02);

      return switch (face) {
         case WEST -> new Vec3(pos.getX(), y, z);
         case EAST -> new Vec3(pos.getX() + 1.0, y, z);
         case DOWN -> new Vec3(x, pos.getY(), z);
         case UP -> new Vec3(x, pos.getY() + 1.0, z);
         case NORTH -> new Vec3(x, y, pos.getZ());
         case SOUTH -> new Vec3(x, y, pos.getZ() + 1.0);
         default -> throw new MatchException(null, null);
      };
   }

   public static Vec3 getFaceCenter(BlockPos pos, Direction face) {
      return new Vec3(pos.getX() + 0.5 + face.getStepX() * 0.5, pos.getY() + 0.5 + face.getStepY() * 0.5, pos.getZ() + 0.5 + face.getStepZ() * 0.5);
   }

   public static Best evaluate(BlockPos pos, Direction face, Vec3 point, Vec3 eye, Player player, double reach) {
      Vec3 delta = point.subtract(eye);
      double distanceSqr = delta.lengthSqr();
      double safeReach = Math.max(0.0, reach - 0.01);
      if (!(distanceSqr > safeReach * safeReach) && !(distanceSqr <= 1.0E-7)) {
         double distance = Math.sqrt(distanceSqr);
         double incidence = ((eye.x - point.x) * face.getStepX() + (eye.y - point.y) * face.getStepY() + (eye.z - point.z) * face.getStepZ()) / distance;
         if (incidence <= 1.0E-4) {
            return null;
         }

         Rotation rotation = CalculateFovUtil.calculate(point);
         BlockHitResult hit = DidRayTraceHitUtil.raycastBlock(rotation, player, pos, reach);
         if (hit != null && hit.getDirection() == face) {
            Vec3 hitPoint = hit.getLocation();
            double hitDistanceSqr = eye.distanceToSqr(hitPoint);
            if (hitDistanceSqr > safeReach * safeReach) {
               return null;
            }

            double hitDistance = Math.sqrt(Math.max(hitDistanceSqr, 1.0E-7));
            double hitIncidence = ((eye.x - hitPoint.x) * face.getStepX() + (eye.y - hitPoint.y) * face.getStepY() + (eye.z - hitPoint.z) * face.getStepZ())
               / hitDistance;
            if (hitIncidence <= 1.0E-4) {
               return null;
            }

            double normalizedDistance = hitDistanceSqr / (reach * reach);
            double edgeRisk = edgeRisk(pos, face, hitPoint);
            double score = normalizedDistance + (1.0 - Mth.clamp(hitIncidence, 0.0, 1.0)) * 0.18 + edgeRisk * 0.04;
            return new Best(face, hitPoint, CalculateFovUtil.calculate(hitPoint), hit, hitDistanceSqr, hitIncidence, score);
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static Best chooseBetter(Best current, Best candidate) {
      if (candidate == null) {
         return current;
      } else {
         return current != null && !(candidate.score() < current.score()) ? current : candidate;
      }
   }

   public static double edgeRisk(BlockPos pos, Direction face, Vec3 point) {
      double localX = point.x - pos.getX();
      double localY = point.y - pos.getY();
      double localZ = point.z - pos.getZ();
      double first;
      double second;
      switch (face.getAxis()) {
         case X:
            first = localY;
            second = localZ;
            break;
         case Y:
            first = localX;
            second = localZ;
            break;
         case Z:
            first = localX;
            second = localY;
            break;
         default:
            throw new IllegalStateException("Unexpected axis: " + face.getAxis());
      }

      double margin = Math.min(Math.min(first, 1.0 - first), Math.min(second, 1.0 - second));
      return 1.0 - Mth.clamp(margin / 0.5, 0.0, 1.0);
   }
}
