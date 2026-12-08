package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
import tech.templar.ui.RenderColorVertexElement;
import tech.templar.util.render.Ring;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.element.VertexElementType;

public class ArcBatch extends DrawCall {
   public ArcBatch(Runnable preDrawRunnable) {
      this();
      this.preDrawRunnable = preDrawRunnable;
   }

   public ArcBatch() {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.ARC_RING));
   }

   public ArcBatch arc(float cx, float cy, float radius, float thickness, float startDeg, float sweepDeg, Color color) {
      return this.arc(cx, cy, radius, thickness, startDeg, sweepDeg, color, true);
   }

   public ArcBatch arc(float cx, float cy, float radius, float thickness, float startDeg, float sweepDeg, Color color, boolean roundCaps) {
      if (sweepDeg <= 0.0F) {
         return this;
      }

      float halfT = thickness / 2.0F;
      float sweep = Math.min(sweepDeg, 360.0F);
      float mid = (float)Math.toRadians(startDeg + sweep / 2.0F);
      float ap = (float)Math.toRadians(sweep / 2.0F);
      float rotX = (float)Math.cos(mid);
      float rotY = (float)Math.sin(mid);
      float capX = (float)Math.sin(ap);
      float capY = (float)Math.cos(ap);
      float e = radius + halfT + 2.0F;
      float packedHalfT = roundCaps ? halfT : -halfT;
      this.vertexArc(cx - e, cy - e, cx, cy, radius, packedHalfT, rotX, rotY, capX, capY, color);
      this.vertexArc(cx - e, cy + e, cx, cy, radius, packedHalfT, rotX, rotY, capX, capY, color);
      this.vertexArc(cx + e, cy + e, cx, cy, radius, packedHalfT, rotX, rotY, capX, capY, color);
      this.vertexArc(cx + e, cy - e, cx, cy, radius, packedHalfT, rotX, rotY, capX, capY, color);
      return this;
   }

   public void vertexArc(float x, float y, float cx, float cy, float radius, float halfT, float rotX, float rotY, float capX, float capY, Color color) {
      this.meshBuilder
         .vertex(x, y, 0.0F)
         .element("Color", RenderColorVertexElement.RENDER_COLOR, color)
         .element("Rect Position", VertexElementType.FLOAT, cx, cy)
         .element("Ring", VertexElementType.FLOAT, radius, halfT)
         .element("Rot", VertexElementType.FLOAT, rotX, rotY)
         .element("Cap", VertexElementType.FLOAT, capX, capY);
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().ARC_RING);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      CometRenderer.draw(this.mesh, false);
   }
}
