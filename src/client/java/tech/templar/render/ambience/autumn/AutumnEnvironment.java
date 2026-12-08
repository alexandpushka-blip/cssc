package tech.templar.render.ambience.autumn;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Shared wind and canopy snapshot for the existing leaf simulation. */
public final class AutumnEnvironment {
   private static List<BlockPos> canopy = List.of();
   private AutumnEnvironment() { }

   public static Vec3 wind(float ticks, AutumnSettings settings) {
      double time = ticks * 0.05;
      double direction = Math.toRadians(settings.windDirection());
      double strength = settings.windStrength() * 0.025;
      if (settings.dynamicWind()) {
         direction += Math.sin(time * 0.09) * 0.30;
         strength *= 0.75 + Math.sin(time * 0.17) * 0.18 + Math.sin(time * 0.041) * 0.12;
      }
      return new Vec3(Math.cos(direction) * strength, 0.0, Math.sin(direction) * strength);
   }

   public static void canopySources(List<BlockPos> sources) { canopy = List.copyOf(sources); }
   public static List<BlockPos> canopySources() { return canopy; }
}
