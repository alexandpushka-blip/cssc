package tech.templar.util.math;
import tech.templar.world.Entity;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record Collider(net.minecraft.world.entity.Entity entity, AABB box, Vec3 movement, AABB bounds) {
}
