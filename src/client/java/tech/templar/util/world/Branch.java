package tech.templar.util.world;
import tech.templar.world.Rotation;

public record Branch(Rotation rotation, double error, int ticks, boolean valid, boolean water) {
}
