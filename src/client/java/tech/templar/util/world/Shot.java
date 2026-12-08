package tech.templar.util.world;
import tech.templar.world.Rotation;

public record Shot(Rotation rotation, boolean hit, boolean blocked, double score, int flightTicks, double impactProgress) {
}
