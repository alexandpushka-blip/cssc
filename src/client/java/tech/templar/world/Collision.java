package tech.templar.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public record Collision(Vec3 position, double distanceSq, Direction blockFace, BlockPos blockPos) {
}
