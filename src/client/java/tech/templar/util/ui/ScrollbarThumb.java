package tech.templar.util.ui;
import tech.templar.util.math.Geometry;

public record ScrollbarThumb(float x, float top, float trackHeight, float thumbTop, float thumbHeight) {

   public static ScrollbarThumb of(Geometry layout, double scroll, int contentHeight) {
      float track = layout.viewHeight();
      float thumb = Math.min(track, Math.max(14.0F, track * track / Math.max(1, contentHeight)));
      float top = layout.top() + (track - thumb) * (float)(scroll / Math.max(1.0F, contentHeight - track));
      return new ScrollbarThumb(layout.left() + layout.width() + 3, layout.top(), track, top, thumb);
   }

   public boolean hit(double px, double py) {
      return px >= this.x - 4.0F && px <= this.x + 5.0F && py >= this.top && py <= this.top + this.trackHeight;
   }
}
