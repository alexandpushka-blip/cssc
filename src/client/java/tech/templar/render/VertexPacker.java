package tech.templar.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public final class VertexPacker implements VertexConsumer {
   public final FloatArrayList data = new FloatArrayList(720);

   public VertexConsumer addVertex(float x, float y, float z) {
      this.data.add(x);
      this.data.add(y);
      this.data.add(z);
      this.data.add(0.0F);
      this.data.add(0.0F);
      return this;
   }

   public VertexConsumer setUv(float u, float v) {
      this.data.set(this.data.size() - 2, u);
      this.data.set(this.data.size() - 1, v);
      return this;
   }

   public VertexConsumer setColor(int r, int g, int b, int a) {
      return this;
   }

   public VertexConsumer setColor(int color) {
      return this;
   }

   public VertexConsumer setUv1(int u, int v) {
      return this;
   }

   public VertexConsumer setUv2(int u, int v) {
      return this;
   }

   public VertexConsumer setNormal(float x, float y, float z) {
      return this;
   }

   public VertexConsumer setLineWidth(float width) {
      return this;
   }
}
