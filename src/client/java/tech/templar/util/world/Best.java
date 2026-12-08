package tech.templar.util.world;
import tech.templar.world.Rotation;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public record Best(Direction face, Vec3 point, Rotation rotation, BlockHitResult hit, double distanceSqr, double incidence, double score) {
}
