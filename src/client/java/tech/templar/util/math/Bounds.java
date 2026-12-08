package tech.templar.util.math;

public record Bounds(float x, float y, float width, float height) {

   public static Bounds of(float x, float y, float width, float height) {
      return new Bounds(x, y, width, height);
   }

   public float right() {
      return this.x + this.width;
   }

   public float bottom() {
      return this.y + this.height;
   }

   public boolean intersects(Bounds other) {
      return this.x <= other.right() && this.right() >= other.x() && this.y <= other.bottom() && this.bottom() >= other.y();
   }

   public Bounds union(Bounds other) {
      float x1 = Math.min(this.x, other.x());
      float y1 = Math.min(this.y, other.y());
      float x2 = Math.max(this.right(), other.right());
      float y2 = Math.max(this.bottom(), other.bottom());
      return new Bounds(x1, y1, x2 - x1, y2 - y1);
   }
}
