package tech.templar.render;

import com.mojang.blaze3d.vertex.VertexConsumer;

public final class MutableVertex implements VertexConsumer {
   public float x;
   public float y;
   public float z;
   public float u;
   public float v;
   public int r = 255;
   public int g = 255;
   public int b = 255;
   public int a = 255;
   public boolean pending;

   public VertexConsumer addVertex(float x, float y, float z) {
      this.commit();
      this.x = x;
      this.y = y;
      this.z = z;
      this.pending = true;
      return this;
   }

   public void commit() {
      if (this.pending && GhostModelBatch.vertexCount < 262144) {
         GhostModelBatch.staging
            .putFloat(this.x)
            .putFloat(this.y)
            .putFloat(this.z)
            .putFloat(this.u)
            .putFloat(this.v)
            .put((byte)this.r)
            .put((byte)this.g)
            .put((byte)this.b)
            .put((byte)this.a);
         GhostModelBatch.vertexCount++;
         this.pending = false;
      } else {
         this.pending = false;
      }
   }

   public void finish() {
      this.commit();
   }

   public VertexConsumer setColor(int red, int green, int blue, int alpha) {
      this.r = red;
      this.g = green;
      this.b = blue;
      this.a = alpha;
      return this;
   }

   public VertexConsumer setColor(int argb) {
      return this.setColor(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, argb >>> 24 & 0xFF);
   }

   public VertexConsumer setUv(float u, float v) {
      this.u = u;
      this.v = v;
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
