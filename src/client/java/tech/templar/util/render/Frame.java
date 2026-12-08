package tech.templar.util.render;

import net.minecraft.world.phys.Vec3;

public record Frame(Vec3 position, Vec3 forward, Vec3 side, Vec3 up) {
}
