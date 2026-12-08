package tech.templar.util.world;
import tech.templar.world.Rotation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public record WebPlacement(BlockPos blockPos, Rotation rotation, Direction face) {
}
