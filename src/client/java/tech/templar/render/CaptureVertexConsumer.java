package tech.templar.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import net.minecraft.resources.Identifier;

public final class CaptureVertexConsumer implements VertexConsumer {
   public final FloatArrayList positions = new FloatArrayList();
   public final FloatArrayList uvs = new FloatArrayList();
   public int maxVertices;
   public boolean accepted;
   public Identifier texture;

   public void reset(int maxVertices, Identifier texture) {
      this.maxVertices = maxVertices;
      this.texture = texture;
      this.positions.clear();
      this.uvs.clear();
      this.accepted = false;
   }

   public int vertexCount() {
      return this.positions.size() / 3;
   }

   public VertexConsumer addVertex(float x, float y, float z) {
      this.accepted = this.vertexCount() < this.maxVertices && finite(x) && finite(y) && finite(z);
      if (this.accepted) {
         this.positions.add(x);
         this.positions.add(y);
         this.positions.add(z);
         this.uvs.add(0.0F);
         this.uvs.add(0.0F);
      }

      return this;
   }

   public VertexConsumer setColor(int red, int green, int blue, int alpha) {
      return this;
   }

   public VertexConsumer setColor(int color) {
      return this;
   }

   public VertexConsumer setUv(float u, float v) {
      if (this.accepted) {
         this.uvs.set(this.uvs.size() - 2, u);
         this.uvs.set(this.uvs.size() - 1, v);
      }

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

   public static boolean finite(float value) {
      return Float.isFinite(value) && Math.abs(value) < 512.0F;
   }
}
