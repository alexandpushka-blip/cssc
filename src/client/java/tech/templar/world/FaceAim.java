package tech.templar.world;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public record FaceAim(Direction face, Vec3 point, Rotation rotation, double distanceSqr, double rotationDelta) {
}
