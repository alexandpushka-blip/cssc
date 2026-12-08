package tech.templar.util.math;

import net.minecraft.client.Minecraft;

public record Geometry(int left, int width, int top, int bottom, int columns, int gap, int rowHeight, int rowGap) {

   public static Geometry of(int width, int height, boolean video) {
      int content = Math.max(100, Math.min(410, width - 24));
      int columns = content >= 300 ? 2 : 1;
      int top = video ? 78 : 58;
      float scale = (float)Minecraft.getInstance().getWindow().getScreenWidth() / Math.max(1, width);
      int rowGap = Math.max(3, (int)Math.ceil(6.0F / scale));
      int columnGap = Math.max(4, (int)Math.ceil(6.0F / scale));
      return new Geometry((width - content) / 2, content, Math.min(top, Math.max(40, height / 3)), Math.max(52, height - 46), columns, columnGap, 22, rowGap);
   }

   public int buttonHeight() {
      return Math.max(1, this.rowHeight - this.rowGap);
   }

   public int columnWidth() {
      return (this.width - (this.columns - 1) * this.gap) / this.columns;
   }

   public int viewHeight() {
      return Math.max(this.rowHeight, this.bottom - this.top);
   }
}
