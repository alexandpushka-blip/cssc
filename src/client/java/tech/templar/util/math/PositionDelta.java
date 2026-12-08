package tech.templar.util.math;

import java.util.concurrent.ThreadLocalRandom;
import lombok.Generated;
import net.minecraft.world.phys.Vec3;

public final class PositionDelta {
   public static Vec3 positionDiff(Vec3 prev, Vec3 pos) {
      return new Vec3(Math.abs(pos.x - prev.x), 0.0, Math.abs(pos.z - prev.z));
   }

   public static float random(float origin, float bound) {
      return origin >= bound ? ThreadLocalRandom.current().nextFloat(bound - 1.0E-6F, origin) : ThreadLocalRandom.current().nextFloat(origin, bound);
   }

   public static double random(double origin, double bound) {
      return origin > bound ? ThreadLocalRandom.current().nextDouble(bound - 1.0E-6F, origin) : ThreadLocalRandom.current().nextDouble(origin, bound);
   }

   public static boolean isHovered(int mouseX, int mouseY, int x, int y, int width, int height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   public static boolean isHovered(int mouseX, int mouseY, float x, float y, float width, float height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   public static boolean isHovered(int mouseX, int mouseY, double x, double y, double width, double height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   public static boolean isHovered(float mouseX, float mouseY, int x, int y, int width, int height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   public static boolean isHovered(float mouseX, float mouseY, float x, float y, float width, float height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   public static boolean isHovered(float mouseX, float mouseY, double x, double y, double width, double height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   public static boolean isHovered(double mouseX, double mouseY, int x, int y, int width, int height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   public static boolean isHovered(double mouseX, double mouseY, float x, float y, float width, float height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   public static boolean isHovered(double mouseX, double mouseY, double x, double y, double width, double height) {
      return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
   }

   @Generated
   public PositionDelta() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }
}
