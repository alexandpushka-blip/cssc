package tech.templar.util.world;
import tech.templar.util.combat.Action;
import tech.templar.world.Entity;
import tech.templar.world.Rotation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public record PlaceData(
   BlockPos pos, Direction face, double damage, Rotation rotation, Action action, net.minecraft.world.entity.Entity entity, BlockPos checkPos
) {
}
