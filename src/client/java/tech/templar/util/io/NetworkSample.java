package tech.templar.util.io;

import net.minecraft.world.phys.Vec3;

public record NetworkSample(Vec3 velocity, boolean fresh) {
}
