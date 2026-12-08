package tech.templar.util.world;

import net.minecraft.world.phys.Vec3;

public record RocketSelection(Vec3 velocity, Vec3 movement, Vec3 centre, Vec3 min, Vec3 max, boolean aligned) {
}
