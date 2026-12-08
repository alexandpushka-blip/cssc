package tech.templar.util.world;
import tech.templar.world.Rotation;

import net.minecraft.core.Direction;

public record FaceDefensive(Direction face, double damage, Rotation rotation) {
}
