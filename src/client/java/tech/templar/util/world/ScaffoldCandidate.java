package tech.templar.util.world;

import net.minecraft.core.BlockPos;

public record ScaffoldCandidate(ScaffoldPlacement data, BlockPos target) {
}
