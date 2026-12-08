package tech.templar.render;
import tech.templar.util.math.Vertice;

import com.mojang.blaze3d.vertex.VertexConsumer;

public record MeshGeometry(Vertice[] vertices) {

   public void render(com.mojang.blaze3d.vertex.PoseStack.Pose matrix, VertexConsumer consumer, int light, int overlay, int color) {
      for (Vertice vertex : this.vertices) {
         consumer.addVertex(matrix, vertex.x(), vertex.y(), vertex.z())
            .setColor(color)
            .setUv(vertex.u(), vertex.v())
            .setOverlay(overlay)
            .setLight(light)
            .setNormal(matrix, vertex.nx(), vertex.ny(), vertex.nz());
      }
   }
}
