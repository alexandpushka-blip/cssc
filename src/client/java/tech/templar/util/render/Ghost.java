package tech.templar.util.render;

import net.minecraft.resources.Identifier;

public record Ghost(
   double x,
   double y,
   double z,
   float yaw,
   float pitch,
   float widthScale,
   float heightScale,
   float motion,
   float phase,
   double driftX,
   double driftZ,
   boolean critical,
   Identifier skin,
   int poseKind,
   float mirror,
   int bodyPose,
   long spawnTime
) {
}
