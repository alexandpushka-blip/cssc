package tech.templar.render.ambience;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.DirtPathBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Snow support geometry for the bundled vanilla 26.2 models. */
public final class SnowBlockShapes {
    private SnowBlockShapes() {
    }

    /**
     * Returns block-local boxes, in units of one block. Their upper faces are
     * candidate snow surfaces, not a collision shape or a mesh to render whole.
     * Fence/wall/gate boxes have disjoint XZ footprints and only their highest
     * model faces survive. Native shapes still require the caller to remove
     * internal/covered faces, including coverage from neighbouring blocks.
     * Resource-pack replacements and unrecognised partial supports are not inferred.
     */
    public static List<AABB> surfaces(BlockState state, BlockGetter level, BlockPos pos) {
        if (sheltersWithoutSnow(state)) {
            return List.of();
        }

        Block block = state.getBlock();
        // These must precede the collision check: an open gate still has posts
        // and swung leaves even though its collision shape is empty.
        if (block instanceof FenceBlock) {
            return fence(state);
        }
        if (block instanceof WallBlock) {
            return wall(state);
        }
        if (block instanceof FenceGateBlock) {
            return gate(state);
        }

        // Do not exclude FLOWERS wholesale: it also contains full leaf blocks.
        // CLIMBABLE intentionally excludes scaffolding as an unverified model.
        if (block instanceof ChorusFlowerBlock || state.is(BlockTags.CROPS) || state.is(BlockTags.SMALL_FLOWERS)
                || state.is(BlockTags.CLIMBABLE)) {
            return List.of();
        }
        VoxelShape collision = state.getCollisionShape(level, pos);
        if (collision.isEmpty()) {
            return List.of();
        }
        VoxelShape outline = state.getShape(level, pos);
        if (outline.isEmpty()) {
            return List.of();
        }

        if (block instanceof SlabBlock || block instanceof StairBlock
                || block instanceof CarpetBlock || block instanceof TrapDoorBlock
                || block instanceof DirtPathBlock) {
            return outline.toAabbs();
        }
        // Conservative admission: collision alone cannot validate the visible
        // top of bell/grindstone/campfire/pane/chest/etc. Unverified partial
        // shapes pass snow through rather than producing unsupported caps.
        if (Block.isShapeFullBlock(collision) && Block.isShapeFullBlock(outline)) {
            return outline.toAabbs();
        }
        return List.of();
    }

    /**
     * Farmland receives no snow, but stops it reaching surfaces underneath.
     * The caller must shelter the full local XZ square [0,1] x [0,1] at Y=15/16;
     * this boolean does not itself create that mask or return shelter geometry.
     * Rejected plants/decorations do not shelter via this method.
     */
    public static boolean sheltersWithoutSnow(BlockState state) {
        return state.getBlock() instanceof FarmlandBlock;
    }

    private static List<AABB> fence(BlockState state) {
        List<AABB> model = new ArrayList<>(9);
        model.add(box(6, 0, 6, 10, 16, 10));
        if (state.getValue(FenceBlock.NORTH)) {
            fenceSide(model, 0);
        }
        if (state.getValue(FenceBlock.EAST)) {
            fenceSide(model, 1);
        }
        if (state.getValue(FenceBlock.SOUTH)) {
            fenceSide(model, 2);
        }
        if (state.getValue(FenceBlock.WEST)) {
            fenceSide(model, 3);
        }
        return topFaces(model);
    }

    private static void fenceSide(List<AABB> model, int turns) {
        // fence_side.json: outline is wider and one pixel too tall.
        model.add(rotate(box(7, 12, 0, 9, 15, 9), turns));
        model.add(rotate(box(7, 6, 0, 9, 9, 9), turns));
    }

    private static List<AABB> wall(BlockState state) {
        List<AABB> model = new ArrayList<>(5);
        if (state.getValue(WallBlock.UP)) {
            model.add(box(4, 0, 4, 12, 16, 12));
        }
        wallSide(model, state.getValue(WallBlock.NORTH), 0);
        wallSide(model, state.getValue(WallBlock.EAST), 1);
        wallSide(model, state.getValue(WallBlock.SOUTH), 2);
        wallSide(model, state.getValue(WallBlock.WEST), 3);
        return topFaces(model);
    }

    private static void wallSide(List<AABB> model, WallSide side, int turns) {
        if (side != WallSide.NONE) {
            model.add(rotate(box(5, 0, 0, 11, side == WallSide.TALL ? 16 : 14, 8), turns));
        }
    }

    private static List<AABB> gate(BlockState state) {
        List<AABB> model = new ArrayList<>(8);
        // template_fence_gate*.json are authored facing SOUTH. All IN_WALL
        // coordinates are exactly three model pixels below their ordinary form.
        int dy = state.getValue(FenceGateBlock.IN_WALL) ? -3 : 0;
        gateBox(model, dy, 0, 5, 7, 2, 16, 9);
        gateBox(model, dy, 14, 5, 7, 16, 16, 9);
        if (state.getValue(FenceGateBlock.OPEN)) {
            gateBox(model, dy, 0, 6, 13, 2, 15, 15);
            gateBox(model, dy, 14, 6, 13, 16, 15, 15);
            gateBox(model, dy, 0, 6, 9, 2, 9, 13);
            gateBox(model, dy, 0, 12, 9, 2, 15, 13);
            gateBox(model, dy, 14, 6, 9, 16, 9, 13);
            gateBox(model, dy, 14, 12, 9, 16, 15, 13);
        } else {
            gateBox(model, dy, 6, 6, 7, 8, 15, 9);
            gateBox(model, dy, 8, 6, 7, 10, 15, 9);
            gateBox(model, dy, 2, 6, 7, 6, 9, 9);
            gateBox(model, dy, 2, 12, 7, 6, 15, 9);
            gateBox(model, dy, 10, 6, 7, 14, 9, 9);
            gateBox(model, dy, 10, 12, 7, 14, 15, 9);
        }
        int turns = gateTurns(state.getValue(FenceGateBlock.FACING));
        for (int i = 0; i < model.size(); i++) {
            model.set(i, rotate(model.get(i), turns));
        }
        return topFaces(model);
    }

    private static void gateBox(List<AABB> model, int dy,
                                int x0, int y0, int z0, int x1, int y1, int z1) {
        model.add(box(x0, y0 + dy, z0, x1, y1 + dy, z1));
    }

    private static int gateTurns(Direction facing) {
        // Matches oak_fence_gate blockstate JSON: S=0, W=90, N=180, E=270.
        return switch (facing) {
            case SOUTH -> 0;
            case WEST -> 1;
            case NORTH -> 2;
            case EAST -> 3;
            default -> throw new IllegalArgumentException("Non-horizontal gate facing: " + facing);
        };
    }

    private static AABB box(int x0, int y0, int z0, int x1, int y1, int z1) {
        return new AABB(x0 / 16.0, y0 / 16.0, z0 / 16.0,
                x1 / 16.0, y1 / 16.0, z1 / 16.0);
    }

    /** A positive JSON Y quarter-turn: NORTH -> EAST, SOUTH -> WEST. */
    private static AABB rotate(AABB box, int turns) {
        return switch (turns & 3) {
            case 0 -> box;
            case 1 -> new AABB(1 - box.maxZ, box.minY, box.minX,
                    1 - box.minZ, box.maxY, box.maxX);
            case 2 -> new AABB(1 - box.maxX, box.minY, 1 - box.maxZ,
                    1 - box.minX, box.maxY, 1 - box.minZ);
            default -> new AABB(box.minZ, box.minY, 1 - box.maxX,
                    box.maxZ, box.maxY, 1 - box.minX);
        };
    }

    /** Exact XZ partition: discard lower rails and faces underneath posts. */
    private static List<AABB> topFaces(List<AABB> model) {
        if (model.isEmpty()) {
            return List.of();
        }
        TreeSet<Double> xEdges = new TreeSet<>();
        TreeSet<Double> zEdges = new TreeSet<>();
        for (AABB box : model) {
            xEdges.add(box.minX);
            xEdges.add(box.maxX);
            zEdges.add(box.minZ);
            zEdges.add(box.maxZ);
        }
        double[] xs = xEdges.stream().mapToDouble(Double::doubleValue).toArray();
        double[] zs = zEdges.stream().mapToDouble(Double::doubleValue).toArray();
        List<AABB> result = new ArrayList<>();
        for (int x = 0; x + 1 < xs.length; x++) {
            for (int z = 0; z + 1 < zs.length; z++) {
                AABB highest = null;
                for (AABB box : model) {
                    if (box.minX <= xs[x] && box.maxX >= xs[x + 1]
                            && box.minZ <= zs[z] && box.maxZ >= zs[z + 1]
                            && (highest == null || box.maxY > highest.maxY)) {
                        highest = box;
                    }
                }
                if (highest != null) {
                    result.add(new AABB(xs[x], highest.minY, zs[z],
                            xs[x + 1], highest.maxY, zs[z + 1]));
                }
            }
        }
        return List.copyOf(result);
    }
}
