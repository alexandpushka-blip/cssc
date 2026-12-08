package tech.templar.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public record CrystalPlacement(BlockPos defensivePos, Rotation rotation, Direction direction, double damage, double awaitingDamage, boolean needToBreak) {
}
