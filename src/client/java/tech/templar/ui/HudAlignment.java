package tech.templar.ui;

import java.util.List;
import tech.templar.util.ui.Bound;
import tech.templar.util.world.BestY;

/** Snap geometry in the same coordinates as the HUD's rendered bounds. */
public final class HudAlignment {
   private HudAlignment() {
   }

   public static Result snap(Bound moving, double scaledWidth, double scaledHeight, List<Bound> targets) {
      float px = moving.x();
      float py = moving.y();
      float w = moving.width();
      float h = moving.height();
      double centerX = scaledWidth / 2.0;
      double centerY = scaledHeight / 2.0;
      BestY bestX = BestY.better(BestY.none(), (float)(centerX - (px + w / 2.0)), (float)centerX);
      BestY bestY = BestY.better(BestY.none(), (float)(centerY - (py + h / 2.0)), (float)centerY);
      boolean screenCenterX = bestX.hit();
      boolean screenCenterY = bestY.hit();

      // A nearby element edge must not steal the screen's center guide.
      if (!screenCenterX) {
         bestX = BestY.better(bestX, -px, 0.0F);
         bestX = BestY.better(bestX, (float)(scaledWidth - (px + w)), (float)scaledWidth);
      }
      if (!screenCenterY) {
         bestY = BestY.better(bestY, -py, 0.0F);
         bestY = BestY.better(bestY, (float)(scaledHeight - (py + h)), (float)scaledHeight);
      }

      for (Bound target : targets) {
         float tx = target.x();
         float ty = target.y();
         float tw = target.width();
         float th = target.height();
         float tcx = (float)(tx + tw / 2.0);
         float tcy = (float)(ty + th / 2.0);
         float tr = tx + tw;
         float tb = ty + th;
         if (!screenCenterX) {
            bestX = BestY.better(bestX, tx - px, tx);
            bestX = BestY.better(bestX, (float)(tcx - (px + w / 2.0)), tcx);
            bestX = BestY.better(bestX, tr - (px + w), tr);
            bestX = BestY.better(bestX, tr - px, tr);
            bestX = BestY.better(bestX, tx - (px + w), tx);
         }
         if (!screenCenterY) {
            bestY = BestY.better(bestY, ty - py, ty);
            bestY = BestY.better(bestY, (float)(tcy - (py + h / 2.0)), tcy);
            bestY = BestY.better(bestY, tb - (py + h), tb);
            bestY = BestY.better(bestY, tb - py, tb);
            bestY = BestY.better(bestY, ty - (py + h), ty);
         }
      }

      float x = screenCenterX ? (float)(centerX - w / 2.0) : px + (bestX.hit() ? bestX.delta() : 0.0F);
      float y = screenCenterY ? (float)(centerY - h / 2.0) : py + (bestY.hit() ? bestY.delta() : 0.0F);
      return new Result(x, y, bestX.hit() ? bestX.guide() : Float.NaN, bestY.hit() ? bestY.guide() : Float.NaN);
   }

   public record Result(float x, float y, float guideX, float guideY) {
   }
}
