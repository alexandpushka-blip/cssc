package tech.templar.render;
import tech.templar.util.render.Painter;

import java.util.Map;

public final class IconRenderer {
   public static final Map<String, float[][]> PATHS = Map.ofEntries(
      Map.entry("\ue5c4", new float[][]{{19.0F, 12.0F, 5.0F, 12.0F}, {11.0F, 6.0F, 5.0F, 12.0F, 11.0F, 18.0F}}),
      Map.entry("\ue5ca", new float[][]{{4.0F, 12.0F, 9.0F, 17.0F, 20.0F, 5.0F}}),
      Map.entry("\ue5cd", new float[][]{{6.0F, 6.0F, 18.0F, 18.0F}, {18.0F, 6.0F, 6.0F, 18.0F}}),
      Map.entry("\ue314", new float[][]{{15.0F, 5.0F, 8.0F, 12.0F, 15.0F, 19.0F}}),
      Map.entry("\ue315", new float[][]{{9.0F, 5.0F, 16.0F, 12.0F, 9.0F, 19.0F}}),
      Map.entry(
         "\uf19e",
         new float[][]{
            {
                  8.0F,
                  3.0F,
                  4.0F,
                  5.0F,
                  1.0F,
                  10.0F,
                  5.0F,
                  12.0F,
                  7.0F,
                  9.0F,
                  7.0F,
                  21.0F,
                  17.0F,
                  21.0F,
                  17.0F,
                  9.0F,
                  19.0F,
                  12.0F,
                  23.0F,
                  10.0F,
                  20.0F,
                  5.0F,
                  16.0F,
                  3.0F
            },
            {8.0F, 3.0F, 9.0F, 6.0F, 15.0F, 6.0F, 16.0F, 3.0F}
         }
      ),
      Map.entry(
         "\ue30c", new float[][]{{3.0F, 3.0F, 21.0F, 3.0F, 21.0F, 17.0F, 3.0F, 17.0F, 3.0F, 3.0F}, {12.0F, 17.0F, 12.0F, 21.0F}, {8.0F, 21.0F, 16.0F, 21.0F}}
      ),
      Map.entry(
         "\ue1a1",
         new float[][]{
            {12.0F, 2.0F, 22.0F, 7.0F, 22.0F, 18.0F, 12.0F, 23.0F, 2.0F, 18.0F, 2.0F, 7.0F, 12.0F, 2.0F},
            {2.0F, 7.0F, 12.0F, 12.0F, 22.0F, 7.0F},
            {12.0F, 12.0F, 12.0F, 23.0F},
            {7.0F, 4.5F, 17.0F, 9.5F}
         }
      ),
      Map.entry(
         "\ue312",
         new float[][]{
            {2.0F, 5.0F, 22.0F, 5.0F, 22.0F, 19.0F, 2.0F, 19.0F, 2.0F, 5.0F},
            {5.0F, 9.0F, 6.0F, 9.0F},
            {10.0F, 9.0F, 11.0F, 9.0F},
            {15.0F, 9.0F, 16.0F, 9.0F},
            {19.0F, 9.0F, 20.0F, 9.0F},
            {5.0F, 13.0F, 6.0F, 13.0F},
            {10.0F, 13.0F, 11.0F, 13.0F},
            {15.0F, 13.0F, 16.0F, 13.0F},
            {19.0F, 13.0F, 20.0F, 13.0F},
            {7.0F, 16.0F, 17.0F, 16.0F}
         }
      ),
      Map.entry(
         "\ue050",
         new float[][]{
            {3.0F, 9.0F, 7.0F, 9.0F, 12.0F, 4.0F, 12.0F, 20.0F, 7.0F, 15.0F, 3.0F, 15.0F, 3.0F, 9.0F},
            {16.0F, 7.0F, 18.0F, 9.0F, 18.0F, 15.0F, 16.0F, 17.0F},
            {19.0F, 3.0F, 22.0F, 7.0F, 23.0F, 12.0F, 22.0F, 17.0F, 19.0F, 21.0F}
         }
      ),
      Map.entry(
         "\ue0cb",
         new float[][]{
            {
                  4.0F,
                  4.0F,
                  8.0F,
                  2.0F,
                  17.0F,
                  2.0F,
                  21.0F,
                  5.0F,
                  23.0F,
                  10.0F,
                  22.0F,
                  15.0F,
                  18.0F,
                  19.0F,
                  10.0F,
                  20.0F,
                  3.0F,
                  23.0F,
                  5.0F,
                  18.0F,
                  2.0F,
                  15.0F,
                  1.0F,
                  10.0F,
                  4.0F,
                  4.0F
            }
         }
      ),
      Map.entry(
         "\ue92c",
         new float[][]{{5.0F, 9.0F, 12.0F, 11.0F, 19.0F, 9.0F}, {12.0F, 11.0F, 12.0F, 15.0F}, {12.0F, 15.0F, 8.0F, 21.0F}, {12.0F, 15.0F, 16.0F, 21.0F}}
      ),
      Map.entry(
         "\ue8e2",
         new float[][]{
            {2.0F, 6.0F, 13.0F, 6.0F},
            {7.0F, 2.0F, 7.0F, 6.0F},
            {11.0F, 6.0F, 9.0F, 11.0F, 5.0F, 15.0F},
            {4.0F, 9.0F, 6.0F, 12.0F, 10.0F, 15.0F},
            {12.0F, 21.0F, 17.0F, 10.0F, 22.0F, 21.0F},
            {14.0F, 17.0F, 20.0F, 17.0F}
         }
      ),
      Map.entry("\ue53b", new float[][]{{12.0F, 3.0F, 22.0F, 9.0F, 12.0F, 15.0F, 2.0F, 9.0F, 12.0F, 3.0F}, {2.0F, 14.0F, 12.0F, 20.0F, 22.0F, 14.0F}}),
      Map.entry(
         "\ue429",
         new float[][]{
            {3.0F, 6.0F, 9.0F, 6.0F},
            {14.0F, 6.0F, 21.0F, 6.0F},
            {3.0F, 12.0F, 15.0F, 12.0F},
            {20.0F, 12.0F, 21.0F, 12.0F},
            {3.0F, 18.0F, 5.0F, 18.0F},
            {10.0F, 18.0F, 21.0F, 18.0F},
            {9.0F, 3.0F, 9.0F, 9.0F},
            {15.0F, 9.0F, 15.0F, 15.0F},
            {5.0F, 15.0F, 5.0F, 21.0F}
         }
      )
   );

   public static boolean draw(Painter painter, String icon, float x, float y, float size, int color) {
      float unit = size / 24.0F;
      float stroke = Math.max(0.55F, size * 0.073F);
      float[][] paths = PATHS.get(icon);
      if (paths != null) {
         for (float[] path : paths) {
            for (int i = 2; i < path.length; i += 2) {
               painter.line(x + path[i - 2] * unit, y + path[i - 1] * unit, x + path[i] * unit, y + path[i + 1] * unit, stroke, color);
            }
         }
      }

      if (!icon.equals("\ue8f4")) {
         if (icon.equals("\ue80b")) {
            painter.outline(x + unit, y + unit, size - 2.0F * unit, size - 2.0F * unit, size / 2.0F, stroke, color);
            painter.outline(x + 7.0F * unit, y + unit, 10.0F * unit, size - 2.0F * unit, 5.0F * unit, stroke, color);
            painter.line(x + 2.0F * unit, y + 8.0F * unit, x + 22.0F * unit, y + 8.0F * unit, stroke, color);
            painter.line(x + 2.0F * unit, y + 16.0F * unit, x + 22.0F * unit, y + 16.0F * unit, stroke, color);
            return true;
         }

         if (icon.equals("\ue8b6")) {
            painter.outline(x + 2.0F * unit, y + 2.0F * unit, 14.0F * unit, 14.0F * unit, 7.0F * unit, stroke, color);
            painter.line(x + 15.0F * unit, y + 15.0F * unit, x + 22.0F * unit, y + 22.0F * unit, stroke, color);
            return true;
         }

         if (icon.equals("\ue92c")) {
            painter.outline(x, y, size, size, size / 2.0F, stroke, color);
            painter.rect(x + 10.0F * unit, y + 4.0F * unit, 4.0F * unit, 4.0F * unit, 2.0F * unit, color);
         }

         if (icon.equals("\ue88e")) {
            painter.outline(x, y, size, size, size / 2.0F, stroke, color);
            painter.line(x + 12.0F * unit, y + 10.0F * unit, x + 12.0F * unit, y + 18.0F * unit, stroke, color);
            painter.rect(x + 11.0F * unit, y + 5.0F * unit, 2.0F * unit, 2.0F * unit, unit, color);
            return true;
         } else {
            return paths != null;
         }
      } else {
         float[] eye = new float[]{
            1.0F, 12.0F, 5.0F, 7.0F, 9.0F, 5.0F, 15.0F, 5.0F, 19.0F, 7.0F, 23.0F, 12.0F, 19.0F, 17.0F, 15.0F, 19.0F, 9.0F, 19.0F, 5.0F, 17.0F, 1.0F, 12.0F
         };

         for (int i = 2; i < eye.length; i += 2) {
            painter.line(x + eye[i - 2] * unit, y + eye[i - 1] * unit, x + eye[i] * unit, y + eye[i + 1] * unit, stroke, color);
         }

         painter.outline(x + 9.0F * unit, y + 9.0F * unit, 6.0F * unit, 6.0F * unit, 3.0F * unit, stroke, color);
         return true;
      }
   }
}
