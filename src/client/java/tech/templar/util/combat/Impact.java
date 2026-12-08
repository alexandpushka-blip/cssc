package tech.templar.util.combat;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public record Impact(Vec3 position, @Nullable Direction face, int ticks) {
}
