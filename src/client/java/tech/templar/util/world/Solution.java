package tech.templar.util.world;
import tech.templar.world.Entity;
import tech.templar.world.Path;
import tech.templar.world.Rotation;

import java.util.List;

public record Solution(
   Rotation rotation, boolean clearShot, double confidence, Path path, double latencyTicks, List<net.minecraft.world.entity.Entity> blockers, int maxTicks
) {
}
