package tech.templar.ui;

public final class CardLayout {
   public static final float CONTENT_LEFT = 14.0F;
   public static final float CONTENT_RIGHT = 308.0F;
   public static final float ROW_WIDTH = 294.0F;
   public static final float ROW_HEIGHT = 44.0F;
   public static final float ROW_PITCH = 50.0F;
   public static final float ROW_X = 14.0F;
   public static final float TOP = 96.0F;
   public static final float BOTTOM = 444.0F;
   public static final float BOTTOM_GAP = 6.0F;

   public static float contentHeight(int count) {
      return count <= 0 ? 0.0F : (count - 1) * 50.0F + 44.0F + 6.0F;
   }

   public static float reveal(float target, int index, float viewportHeight) {
      float row = index * 50.0F;
      if (row < target) {
         return row;
      } else {
         return row + 44.0F + 6.0F > target + viewportHeight ? row + 44.0F + 6.0F - viewportHeight : target;
      }
   }
}
