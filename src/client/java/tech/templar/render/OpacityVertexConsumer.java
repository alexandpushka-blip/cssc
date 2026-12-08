package tech.templar.render;

import com.mojang.blaze3d.vertex.VertexConsumer;

public record OpacityVertexConsumer(VertexConsumer delegate, float opacity, boolean premultiplied) implements VertexConsumer {

   public VertexConsumer addVertex(float x, float y, float z) {
      this.delegate.addVertex(x, y, z);
      return this;
   }

   public VertexConsumer setColor(int r, int g, int b, int a) {
      float rgb = this.premultiplied ? this.opacity : 1.0F;
      this.delegate.setColor(Math.round(r * rgb), Math.round(g * rgb), Math.round(b * rgb), Math.round(a * this.opacity));
      return this;
   }

   public VertexConsumer setColor(int color) {
      return this.setColor(color >>> 16 & 0xFF, color >>> 8 & 0xFF, color & 0xFF, color >>> 24);
   }

   public VertexConsumer setUv(float u, float v) {
      this.delegate.setUv(u, v);
      return this;
   }

   public VertexConsumer setUv1(int u, int v) {
      this.delegate.setUv1(u, v);
      return this;
   }

   public VertexConsumer setUv2(int u, int v) {
      this.delegate.setUv2(u, v);
      return this;
   }

   public VertexConsumer setNormal(float x, float y, float z) {
      this.delegate.setNormal(x, y, z);
      return this;
   }

   public VertexConsumer setLineWidth(float width) {
      this.delegate.setLineWidth(width);
      return this;
   }
}
