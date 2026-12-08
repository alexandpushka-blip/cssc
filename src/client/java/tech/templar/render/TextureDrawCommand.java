package tech.templar.render;
import tech.templar.render.core.Color;

public final class TextureDrawCommand {
   public int textureId;
   public float x;
   public float y;
   public float width;
   public float height;
   public float radius;
   public Color color;
   public float u1;
   public float v1;
   public float u2;
   public float v2;
   public boolean nearestFilter;

   public void set(
      int textureId, float x, float y, float width, float height, float radius, Color color, float u1, float v1, float u2, float v2, boolean nearestFilter
   ) {
      this.textureId = textureId;
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
      this.radius = radius;
      this.color = color;
      this.u1 = u1;
      this.v1 = v1;
      this.u2 = u2;
      this.v2 = v2;
      this.nearestFilter = nearestFilter;
   }

   public void appendTo(FaceBatche batch) {
      batch.rectSizedColorUv(this.x, this.y, this.width, this.height, this.radius, this.color, this.u1, this.v1, this.u2, this.v2);
   }
}
