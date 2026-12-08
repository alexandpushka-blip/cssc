import java.util.List;
import net.minecraft.world.phys.Vec3;
import tech.templar.render.particle.MovementTrail;
import tech.templar.render.particle.MovementTrail.Point;

public final class VisualFixVerification {
   public static void main(String[] args) {
      MovementTrail trail = new MovementTrail();
      trail.sample(new Vec3(0, 0, 0), 1.8F, 0, 2.0F, 40.0F, 2.0F);
      trail.sample(new Vec3(6, 0, 0), 1.8F, 1, 2.0F, 40.0F, 2.0F);
      List<Point> samples = List.copyOf(trail.points());
      for (double partial : new double[]{0.0, 0.01, 0.25, 0.50, 0.75, 0.99, 1.0}) {
         Vec3 renderedPlayer = new Vec3(partial * 6.0, 0, 0);
         List<Point> rendered = trail.renderPoints(renderedPlayer, 1.8F, partial, 40.0F, 40.0F);
         require(!rendered.isEmpty(), "Missing path at partial " + partial);
         require(rendered.getLast().position().distanceToSqr(renderedPlayer) < 1.0E-10,
            "Trail head lags behind the player at partial " + partial);
         for (Point point : rendered) {
            require(point.born() <= partial + 1.0E-9, "Future sample rendered ahead of player");
         }
         require(samples.equals(trail.points()), "Rendering changed persistent tick samples");
      }
      trail.sample(new Vec3(6, 0, 6), 1.8F, 2, 2.0F, 40.0F, 2.0F);
      Vec3 corner = new Vec3(6, 0, 3);
      require(trail.renderPoints(corner, 1.8F, 1.5, 40.0F, 40.0F).getLast().position().distanceToSqr(corner) < 1.0E-10,
         "Trail head detached while turning at speed");
      require(trail.sample(new Vec3(100, 0, 100), 1.8F, 3, 2.0F, 40.0F, 2.0F), "Teleport not detected");
      require(trail.points().isEmpty(), "Teleport connected distant locations");
      require(trail.renderPoints(new Vec3(100, 0, 100), 1.8F, 3, 40.0F, 40.0F).isEmpty(), "Old render path survived teleport");
      System.out.println("PASS: high-speed trail head at 7 partial ticks, immutable history, turns and teleport cleanup");
   }

   private static void require(boolean condition, String message) {
      if (!condition) throw new AssertionError(message);
   }
}
