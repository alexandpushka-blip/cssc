package tech.templar.ui;
import tech.templar.util.ui.Bound;

import java.util.Comparator;
import java.util.List;

public final class PanelStacking {
   public static final float GAP = 4.0F;

   public static float shift(float left, float right, float top, float bottom, List<Bound> panels) {
      panels.sort(Comparator.comparingDouble(Bound::y));
      float offset = 0.0F;

      for (Bound panel : panels) {
         if (!(panel.width() <= 0.0F) && !(panel.height() <= 0.0F) && !(panel.x() >= right) && !(panel.x() + panel.width() <= left)) {
            float panelBottom = panel.y() + panel.height() + 4.0F;
            if (panel.y() < bottom + 4.0F + offset && panelBottom > top + offset) {
               offset = panelBottom - top;
            }
         }
      }

      return offset;
   }
}
