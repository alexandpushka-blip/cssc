package tech.templar.util.math;

public record Region(int x0, int y0, int x1, int y1) {

   public boolean overlaps(Region other) {
      return this.x0 <= other.x1 && other.x0 <= this.x1 && this.y0 <= other.y1 && other.y0 <= this.y1;
   }

   public Region union(Region other) {
      return new Region(Math.min(this.x0, other.x0), Math.min(this.y0, other.y0), Math.max(this.x1, other.x1), Math.max(this.y1, other.y1));
   }
}
