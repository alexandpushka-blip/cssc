package tech.templar.base.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Aim points stored as fractions of the target's current bounding box. */
public final class Multipoints extends Setting<List<Vec3>> {
   private static final List<Vec3> DEFAULTS = List.of(
      new Vec3(0.5, 0.85, 0.5), new Vec3(0.5, 0.6, 0.5), new Vec3(0.5, 0.3, 0.5));

   public Multipoints(String name) {
      super(name);
      this.setValue(DEFAULTS);
   }

   @Override
   public void setValue(List<Vec3> points) {
      List<Vec3> valid = new ArrayList<>();
      if (points != null) {
         for (Vec3 point : points) {
            if (point != null && Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z)) {
               Vec3 normalized = new Vec3(Math.clamp(point.x, 0.02, 0.98),
                  Math.clamp(point.y, 0.02, 0.98), Math.clamp(point.z, 0.02, 0.98));
               if (valid.stream().noneMatch(existing -> existing.distanceToSqr(normalized) < 1.0E-6)) {
                  valid.add(normalized);
               }
            }
         }
      }
      super.setValue(List.copyOf(valid));
   }

   public int add(Vec3 point) {
      List<Vec3> points = new ArrayList<>(this.getValue());
      points.add(point);
      this.setValue(points);
      return this.getValue().size() > points.size() - 1 ? this.getValue().size() - 1 : -1;
   }

   public void move(int index, Vec3 point) {
      if (index >= 0 && index < this.getValue().size()) {
         List<Vec3> points = new ArrayList<>(this.getValue());
         points.set(index, point);
         this.setValue(points);
      }
   }

   public void remove(int index) {
      if (index >= 0 && index < this.getValue().size()) {
         List<Vec3> points = new ArrayList<>(this.getValue());
         points.remove(index);
         this.setValue(points);
      }
   }

   public void reset() {
      this.setValue(DEFAULTS);
   }

   public Vec3 worldPoint(Vec3 point, AABB bounds) {
      return new Vec3(bounds.minX + bounds.getXsize() * point.x,
         bounds.minY + bounds.getYsize() * point.y, bounds.minZ + bounds.getZsize() * point.z);
   }

   public Vec3 closestToLook(AABB bounds, Vec3 eye, Vec3 look, java.util.function.Predicate<Vec3> allowed) {
      Vec3 closest = null;
      double best = -Double.MAX_VALUE;
      for (Vec3 point : this.getValue()) {
         Vec3 world = this.worldPoint(point, bounds);
         if (allowed.test(world)) {
            double alignment = world.subtract(eye).normalize().dot(look);
            if (alignment > best) {
               best = alignment;
               closest = world;
            }
         }
      }
      return closest;
   }

   public JsonArray toJson() {
      JsonArray points = new JsonArray();
      for (Vec3 point : this.getValue()) {
         JsonArray coordinates = new JsonArray();
         coordinates.add(point.x);
         coordinates.add(point.y);
         coordinates.add(point.z);
         points.add(coordinates);
      }
      return points;
   }

   public void fromJson(JsonElement element) {
      if (element == null || !element.isJsonArray()) return;
      List<Vec3> points = new ArrayList<>();
      for (JsonElement entry : element.getAsJsonArray()) {
         if (!entry.isJsonArray() || entry.getAsJsonArray().size() != 3) continue;
         JsonArray coordinates = entry.getAsJsonArray();
         try {
            points.add(new Vec3(coordinates.get(0).getAsDouble(), coordinates.get(1).getAsDouble(), coordinates.get(2).getAsDouble()));
         } catch (IllegalStateException | NumberFormatException | UnsupportedOperationException ignored) {
         }
      }
      this.setValue(points);
   }

   @Override
   public Multipoints setVisible(BooleanSupplier visible) {
      this.visible = visible;
      return this;
   }

   @Override
   public Multipoints copy() {
      Multipoints copy = new Multipoints(this.getName());
      copy.setValue(this.getValue());
      return copy;
   }
}
