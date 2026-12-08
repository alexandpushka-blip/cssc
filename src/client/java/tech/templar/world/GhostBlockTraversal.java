package tech.templar.world;

import java.util.Set;
import net.minecraft.core.BlockPos;

public record GhostBlockTraversal(Set<BlockPos> airBlocks, Set<BlockPos> ghostBlocks) {
}
