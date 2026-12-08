package tech.templar.util.ui;

public record Hits(float x, float y, float w, float h, Runnable action) {

   public boolean contains(float px, float py) {
      return px >= this.x && px < this.x + this.w && py >= this.y && py < this.y + this.h;
   }
}
