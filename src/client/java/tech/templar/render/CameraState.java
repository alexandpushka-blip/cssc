package tech.templar.render;

import net.minecraft.world.phys.Vec3;

public record CameraState(Vec3 position, float yaw, float pitch) {
}
