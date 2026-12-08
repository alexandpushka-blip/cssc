package tech.templar.util.world;
import tech.templar.util.math.Shape;
import tech.templar.world.CrystalAnimation;

public record Options(
   Shape shape,
   CrystalAnimation animation,
   float effectSpeed,
   float lineWidth,
   float brightness,
   boolean throughWalls,
   boolean explosionEnabled,
   Explosion explosion,
   float explosionSeconds
) {
}
