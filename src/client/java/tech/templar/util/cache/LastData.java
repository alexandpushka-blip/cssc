package tech.templar.util.cache;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public record LastData(BlockPos blockPos, Direction face) {
}
