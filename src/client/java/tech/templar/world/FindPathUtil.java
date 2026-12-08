package tech.templar.world;
import tech.templar.util.io.Open;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FindPathUtil {
   public static final int MAX_NODES = 8192;
   public static final int MAX_DROP = 4;
   public static final double WALK_COST = 1.0;
   public static final double JUMP_COST = 1.5;
   public static final double DROP_COST = 0.5;
   public static final double BREAK_COST = 5.0;
   public static final int[][] DIRS = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

   public static List<BlockPos> findPath(ClientLevel level, BlockPos start, BlockPos goal) {
      if (start.equals(goal)) {
         return List.of(start);
      }

      if (!isStandable(level, goal)) {
         return List.of();
      }

      Map<BlockPos, Open> nodes = new HashMap<>();
      PriorityQueue<Open> open = new PriorityQueue<>(Comparator.comparingDouble(n -> n.fCost));
      Set<BlockPos> closed = new HashSet<>();
      Open startNode = new Open(start, 0.0, heuristic(start, goal), null);
      nodes.put(start, startNode);
      open.add(startNode);
      int processed = 0;

      while (!open.isEmpty() && processed < 8192) {
         Open current = open.poll();
         processed++;
         if (current.pos.equals(goal)) {
            return reconstructPath(current);
         }

         if (!closed.contains(current.pos)) {
            closed.add(current.pos);

            for (int[] dir : DIRS) {
               expandNeighbors(level, current, goal, dir[0], dir[1], open, nodes, closed);
            }
         }
      }

      return List.of();
   }

   public static void expandNeighbors(
      ClientLevel level, Open current, BlockPos goal, int dx, int dz, PriorityQueue<Open> open, Map<BlockPos, Open> nodes, Set<BlockPos> closed
   ) {
      int cx = current.pos.getX();
      int cy = current.pos.getY();
      int cz = current.pos.getZ();
      int nx = cx + dx;
      int nz = cz + dz;
      BlockPos feet = new BlockPos(nx, cy, nz);
      BlockPos head = new BlockPos(nx, cy + 1, nz);
      BlockPos floor = new BlockPos(nx, cy - 1, nz);
      if (isPassable(level, feet) && isPassable(level, head)) {
         if (isSolid(level, floor)) {
            tryAdd(open, nodes, closed, current, feet, 1.0, goal);
         } else {
            for (int dy = 1; dy <= 4; dy++) {
               BlockPos dropFeet = new BlockPos(nx, cy - dy, nz);
               BlockPos dropHead = new BlockPos(nx, cy - dy + 1, nz);
               BlockPos dropFloor = new BlockPos(nx, cy - dy - 1, nz);
               if (!isPassable(level, dropFeet)) {
                  break;
               }

               if (isPassable(level, dropHead) && isSolid(level, dropFloor)) {
                  tryAdd(open, nodes, closed, current, dropFeet, 1.0 + dy * 0.5, goal);
                  break;
               }
            }
         }
      }

      BlockPos jumpFeet = new BlockPos(nx, cy + 1, nz);
      BlockPos jumpHead = new BlockPos(nx, cy + 2, nz);
      BlockPos jumpFloor = new BlockPos(nx, cy, nz);
      if (isPassable(level, jumpFeet) && isPassable(level, jumpHead) && isSolid(level, jumpFloor)) {
         tryAdd(open, nodes, closed, current, jumpFeet, 1.5, goal);
      }

      if (!isPassable(level, feet) && isBreakable(level, feet) && isSolid(level, floor)) {
         double cost = 6.0;
         if (!isPassable(level, head)) {
            if (!isBreakable(level, head)) {
               return;
            }

            cost += 5.0;
         }

         tryAdd(open, nodes, closed, current, feet, cost, goal);
      }
   }

   public static void tryAdd(PriorityQueue<Open> open, Map<BlockPos, Open> nodes, Set<BlockPos> closed, Open current, BlockPos pos, double cost, BlockPos goal) {
      if (!closed.contains(pos)) {
         double tentativeG = current.gCost + cost;
         Open existing = nodes.get(pos);
         if (existing == null || tentativeG < existing.gCost) {
            Open node = new Open(pos, tentativeG, heuristic(pos, goal), current);
            if (existing != null) {
               open.remove(existing);
            }

            nodes.put(pos, node);
            open.add(node);
         }
      }
   }

   public static List<BlockPos> reconstructPath(Open end) {
      List<BlockPos> path = new ArrayList<>();

      for (Open node = end; node != null; node = node.parent) {
         path.add(node.pos);
      }

      Collections.reverse(path);
      return path;
   }

   public static double heuristic(BlockPos a, BlockPos b) {
      int dx = Math.abs(a.getX() - b.getX());
      int dz = Math.abs(a.getZ() - b.getZ());
      int dy = Math.abs(a.getY() - b.getY());
      return Math.max(dx, dz) + 0.414 * Math.min(dx, dz) + dy;
   }

   public static boolean isPassable(ClientLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return state.getCollisionShape(level, pos).isEmpty();
   }

   public static boolean isSolid(ClientLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      VoxelShape shape = state.getCollisionShape(level, pos);
      return !shape.isEmpty();
   }

   public static boolean isStandable(ClientLevel level, BlockPos pos) {
      return isPassable(level, pos) && isPassable(level, pos.above()) && isSolid(level, pos.below());
   }

   public static boolean isBreakable(ClientLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir()) {
         return false;
      }

      float destroyTime = state.getBlock().defaultDestroyTime();
      return destroyTime > 0.0F && destroyTime < 50.0F;
   }
}
