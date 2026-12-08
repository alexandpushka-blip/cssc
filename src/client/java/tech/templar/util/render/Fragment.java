package tech.templar.util.render;
import tech.templar.util.misc.Sample;

import net.minecraft.world.phys.Vec3;

public record Fragment(Sample sample, Vec3 velocity, long born, long life) {
}
