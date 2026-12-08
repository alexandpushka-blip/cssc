package tech.templar.world;

import net.minecraft.core.BlockPos;

public record BlockTraversal(BlockPos airPos, BlockPos[] ghostPositions) {
}
