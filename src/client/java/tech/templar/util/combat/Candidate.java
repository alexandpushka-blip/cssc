package tech.templar.util.combat;

import net.minecraft.world.phys.Vec3;

public record Candidate(Vec3 direction, double score, int pointIndex, int flightTick) {
}
