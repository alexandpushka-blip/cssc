package tech.templar.util.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public record ScaffoldPlacement(BlockPos neighbor, Direction face) {
}
