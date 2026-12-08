package tech.templar.world;
import tech.templar.render.BlurAware;
import tech.templar.util.math.CalculateFovUtil;
import tech.templar.util.world.Plan;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class BlockFaceFinder implements BlurAware {
   public static final double BOX_EPSILON = 1.0E-5;
   public static final double FACE_INSET = 0.16;
   public static final double HEAD_HEIGHT = 0.62;
   public static final double FEET_HEIGHT = 0.34;
   public static final double UNDER_DEPTH = 0.18;
   public static final double TRAIL_DISTANCE = 0.72;
   public static final Direction[] FACES = Direction.values();
   public static final double[][] FACE_SAMPLES = new double[][]{{0.5, 0.5}, {0.16, 0.16}, {0.16, 0.84}, {0.84, 0.16}, {0.84, 0.84}};

   public Plan find(double lookAhead, boolean cleanBehind) {
      if (mc.player != null && mc.level != null) {
         AABB playerBox = mc.player.getBoundingBox().deflate(1.0E-5);
         Vec3 direction = this.movementDirection();
         Vec3 forward = direction.scale(Math.max(0.0, lookAhead));
         Vec3 backward = cleanBehind ? direction.scale(-0.72) : Vec3.ZERO;
         AABB headBox = new AABB(
            playerBox.minX, Math.max(playerBox.minY, playerBox.maxY - 0.62), playerBox.minZ, playerBox.maxX, playerBox.maxY, playerBox.maxZ
         );
         AABB feetBox = new AABB(
            playerBox.minX, playerBox.minY - 0.18, playerBox.minZ, playerBox.maxX, Math.min(playerBox.maxY, playerBox.minY + 0.34), playerBox.maxZ
         );
         AABB forwardSweep = playerBox.expandTowards(forward).inflate(1.0E-5);
         AABB trailingSweep = cleanBehind && direction.horizontalDistanceSqr() > 1.0E-8 ? playerBox.expandTowards(backward).inflate(1.0E-5) : playerBox;
         AABB scan = this.union(this.union(forwardSweep, trailingSweep), feetBox).inflate(0.02);
         int minX = Mth.floor(scan.minX);
         int minY = Mth.floor(scan.minY);
         int minZ = Mth.floor(scan.minZ);
         int maxX = Mth.floor(scan.maxX - 1.0E-5);
         int maxY = Mth.floor(scan.maxY - 1.0E-5);
         int maxZ = Mth.floor(scan.maxZ - 1.0E-5);
         Vec3 playerCenter = playerBox.getCenter();
         Plan best = null;
         double bestScore = Double.MAX_VALUE;
         MutableBlockPos cursor = new MutableBlockPos();

         for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
               for (int z = minZ; z <= maxZ; z++) {
                  cursor.set(x, y, z);
                  if (this.isReachableCobweb(cursor)) {
                     BlockPos pos = cursor.immutable();
                     AABB blockBox = new AABB(pos);
                     int lane = this.classify(blockBox, playerBox, headBox, feetBox, forwardSweep, trailingSweep, direction, playerCenter, cleanBehind);
                     if (lane >= 0) {
                        FaceAim aim = this.findFaceAim(pos);
                        if (aim != null) {
                           Vec3 offset = blockBox.getCenter().subtract(playerCenter);
                           double forwardDistance = direction.horizontalDistanceSqr() > 1.0E-8 ? offset.x * direction.x + offset.z * direction.z : 0.0;
                           double lateralX = offset.x - direction.x * forwardDistance;
                           double lateralZ = offset.z - direction.z * forwardDistance;
                           double lateral = Math.hypot(lateralX, lateralZ);
                           double contactOrder = lane == 3 ? Math.max(0.0, forwardDistance) : 0.0;
                           double score = lane * 1000.0 + contactOrder * 80.0 + lateral * 12.0 + aim.distanceSqr() + aim.rotationDelta() * 0.015;
                           if (score < bestScore) {
                              bestScore = score;
                              best = new Plan(pos, aim.face(), aim.point(), aim.rotation(), lane, score);
                           }
                        }
                     }
                  }
               }
            }
         }

         return best;
      } else {
         return null;
      }
   }

   public Plan planFor(BlockPos pos) {
      if (!this.isReachableCobweb(pos)) {
         return null;
      }

      FaceAim aim = this.findFaceAim(pos);
      return aim == null ? null : new Plan(pos.immutable(), aim.face(), aim.point(), aim.rotation(), -1, aim.distanceSqr());
   }

   public boolean rayHits(Plan plan) {
      if (plan == null || mc.player == null || mc.level == null) {
         return false;
      }

      if (this.eyeInside(plan.pos())) {
         return true;
      }

      BlockHitResult hit = this.raycast(new Rotation(mc.player), mc.player.blockInteractionRange());
      return hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && hit.getBlockPos().equals(plan.pos()) && hit.getDirection() == plan.face();
   }

   public int classify(
      AABB block, AABB player, AABB head, AABB feet, AABB forwardSweep, AABB trailingSweep, Vec3 direction, Vec3 playerCenter, boolean cleanBehind
   ) {
      if (block.intersects(head)) {
         return 0;
      } else if (block.intersects(player)) {
         return 1;
      } else if (block.intersects(feet)) {
         return 2;
      } else if (block.intersects(forwardSweep)) {
         return 3;
      } else if (cleanBehind && block.intersects(trailingSweep)) {
         Vec3 offset = block.getCenter().subtract(playerCenter);
         double projection = offset.x * direction.x + offset.z * direction.z;
         return projection < 0.0 ? 4 : -1;
      } else {
         return -1;
      }
   }

   public boolean isReachableCobweb(BlockPos pos) {
      return mc.player != null
         && mc.level != null
         && mc.level.getWorldBorder().isWithinBounds(pos)
         && mc.level.getBlockState(pos).is(Blocks.COBWEB)
         && mc.player.isWithinBlockInteractionRange(pos, 0.0);
   }

   public FaceAim findFaceAim(BlockPos pos) {
      Vec3 eyes = mc.player.getEyePosition(1.0F);
      double reach = mc.player.blockInteractionRange();
      boolean inside = this.eyeInside(pos);
      FaceAim best = null;
      double bestScore = Double.MAX_VALUE;

      for (Direction face : FACES) {
         for (double[] sample : FACE_SAMPLES) {
            Vec3 point = this.pointOnFace(pos, face, sample[0], sample[1]);
            double distanceSqr = eyes.distanceToSqr(point);
            if (!(distanceSqr > reach * reach)) {
               Rotation rotation = CalculateFovUtil.calculate(eyes, point);
               BlockHitResult hit = this.raycast(rotation, reach);
               boolean visible = hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                  && hit.getBlockPos().equals(pos)
                  && (hit.getDirection() == face || inside);
               if (visible) {
                  float yawDelta = Math.abs(Mth.wrapDegrees(rotation.getYaw() - mc.player.getYRot()));
                  float pitchDelta = Math.abs(rotation.getPitch() - mc.player.getXRot());
                  double rotationDelta = Math.hypot(yawDelta, pitchDelta);
                  double centerPenalty = Math.abs(sample[0] - 0.5) + Math.abs(sample[1] - 0.5);
                  double score = distanceSqr + rotationDelta * 0.02 + centerPenalty * 0.08;
                  Direction packetFace = inside ? hit.getDirection() : face;
                  if (score < bestScore) {
                     bestScore = score;
                     best = new FaceAim(packetFace, point, rotation, distanceSqr, rotationDelta);
                  }
               }
            }
         }
      }

      return best;
   }

   public BlockHitResult raycast(Rotation rotation, double reach) {
      Vec3 eyes = mc.player.getEyePosition(1.0F);
      Vec3 end = eyes.add(rotation.toVector().scale(reach));
      return mc.level.clip(new ClipContext(eyes, end, net.minecraft.world.level.ClipContext.Block.OUTLINE, Fluid.NONE, mc.player));
   }

   public boolean eyeInside(BlockPos pos) {
      return new AABB(pos).inflate(1.0E-5).contains(mc.player.getEyePosition(1.0F));
   }

   public Vec3 movementDirection() {
      if (mc.player.input != null) {
         Vec2 input = mc.player.input.moveVector;
         if (input.lengthSquared() > 1.0E-6F) {
            double yaw = Math.toRadians(Rotation.cameraYaw());
            double sin = Math.sin(yaw);
            double cos = Math.cos(yaw);
            Vec3 direction = new Vec3(input.x * cos - input.y * sin, 0.0, input.y * cos + input.x * sin);
            if (direction.horizontalDistanceSqr() > 1.0E-8) {
               return direction.normalize();
            }
         }
      }

      Vec3 velocity = mc.player.getDeltaMovement().multiply(1.0, 0.0, 1.0);
      return velocity.horizontalDistanceSqr() > 1.0E-8 ? velocity.normalize() : Vec3.ZERO;
   }

   public Vec3 pointOnFace(BlockPos pos, Direction face, double u, double v) {
      double x = pos.getX();
      double y = pos.getY();
      double z = pos.getZ();

      return switch (face) {
         case WEST -> new Vec3(x, y + v, z + u);
         case EAST -> new Vec3(x + 1.0, y + v, z + u);
         case DOWN -> new Vec3(x + u, y, z + v);
         case UP -> new Vec3(x + u, y + 1.0, z + v);
         case NORTH -> new Vec3(x + u, y + v, z);
         case SOUTH -> new Vec3(x + u, y + v, z + 1.0);
         default -> throw new MatchException(null, null);
      };
   }

   public AABB union(AABB first, AABB second) {
      return new AABB(
         Math.min(first.minX, second.minX),
         Math.min(first.minY, second.minY),
         Math.min(first.minZ, second.minZ),
         Math.max(first.maxX, second.maxX),
         Math.max(first.maxY, second.maxY),
         Math.max(first.maxZ, second.maxZ)
      );
   }
}
