package tech.templar.util.combat;
import tech.templar.util.render.Input;

import net.minecraft.world.phys.Vec3;

public record Inferred(net.minecraft.world.entity.player.Input input, Vec3 velocity) {
}
