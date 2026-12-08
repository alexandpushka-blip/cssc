package tech.templar.world;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record Target(
   Object world,
   int id,
   Vec3 codecBase,
   Vec3 displayedPosition,
   AABB displayedBox,
   Vec3 eye,
   Vec3 eyeMotion,
   double reach,
   boolean outsideDelayRange,
   long sampledAt
) {
}
