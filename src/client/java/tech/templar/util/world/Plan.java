package tech.templar.util.world;
import tech.templar.world.Rotation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public record Plan(BlockPos pos, Direction face, Vec3 point, Rotation rotation, int lane, double score) {
}
