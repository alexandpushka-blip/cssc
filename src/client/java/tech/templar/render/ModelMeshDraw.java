package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
import tech.templar.render.core.Texture;
import tech.templar.auth.GetSkinUtil;
import tech.templar.ui.RenderColorVertexElement;
import tech.templar.util.render.Face;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModelMeshDraw extends DrawCall {
   public static final Map<ModelGeometryKey, List<ModelSurface>> GEOMETRY = new LinkedHashMap<>(8, 0.75F, true);
   public final int texture;
   public final List<Face> faces = new ArrayList<>(72);
   public final float cx;
   public final float cy;
   public final float scale;
   public final float yaw;
   public final float alpha;
   public final byte[] layerMask;

   public ModelMeshDraw(int texture, float cx, float cy, float scale, float yaw, float alpha, byte[] layerMask) {
      super(com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(DrawMode.QUADS, CrmVertexFormats.POSITION_TEXTURE_COLOR));
      this.texture = texture;
      this.cx = cx;
      this.cy = cy;
      this.scale = scale;
      this.yaw = yaw;
      this.alpha = alpha;
      this.layerMask = layerMask;
   }

   public static void draw(String name, float cx, float cy, float scale, float yaw, float alpha) {
      int texture = GetSkinUtil.getSkinGlId(name);
      if (texture >= 0) {
         TextureIdResolver.filtering(texture, 9728);

         try (ModelMeshDraw model = new ModelMeshDraw(texture, cx, cy, scale, yaw, alpha, GetSkinUtil.getLayerMask(name))) {
            boolean slim = GetSkinUtil.isSlim(name);
            ModelGeometryKey key = new ModelGeometryKey(model.layerMask, slim);
            List<ModelSurface> surfaces = GEOMETRY.get(key);
            if (surfaces == null) {
               surfaces = ModelMeshBuilder.build(model.layerMask, slim);
               if (GEOMETRY.size() >= 8) {
                  GEOMETRY.remove(GEOMETRY.keySet().iterator().next());
               }

               GEOMETRY.put(key, surfaces);
            }

            for (ModelSurface surface : surfaces) {
               model.face(surface.points(), surface.nx(), surface.ny(), surface.nz(), surface.u(), surface.v(), surface.w(), surface.h(), surface.light());
            }

            model.faces.sort(Comparator.comparingDouble(Face::depth).reversed());

            for (Face face : model.faces) {
               Color color = Color.of(face.light(), face.light(), face.light(), alpha * Color.getGlobalAlpha());
               float[][] uv = new float[][]{{face.u1(), face.v1()}, {face.u1(), face.v2()}, {face.u2(), face.v2()}, {face.u2(), face.v1()}};

               for (int i = 0; i < 4; i++) {
                  model.meshBuilder
                     .vertex(face.points()[i][0], face.points()[i][1], 0.0F)
                     .element("Texture", VertexElementType.FLOAT, uv[i][0] / 64.0F, uv[i][1] / 64.0F)
                     .element("Color", RenderColorVertexElement.RENDER_COLOR, color);
               }
            }

            model.build().tryDraw();
         }
      }
   }

   public float[] transform(float x, float y, float z) {
      float c = (float)Math.cos(this.yaw);
      float s = (float)Math.sin(this.yaw);
      float rx = x * c + z * s;
      float rz = -x * s + z * c;
      float pitch = 0.12F;
      float cp = (float)Math.cos(pitch);
      float sp = (float)Math.sin(pitch);
      return new float[]{this.cx + rx * this.scale, this.cy + ((y - 16.0F) * cp - rz * sp) * this.scale, (y - 16.0F) * sp + rz * cp};
   }

   public void face(float[][] p, float nx, float ny, float nz, float u, float v, float w, float h, float light) {
      float depthNormal = (-nx * (float)Math.sin(this.yaw) + nz * (float)Math.cos(this.yaw)) * (float)Math.cos(0.12) + ny * (float)Math.sin(0.12);
      if (!(depthNormal >= 0.0F)) {
         float[][] projected = new float[4][];
         float depth = 0.0F;

         for (int i = 0; i < 4; i++) {
            projected[i] = this.transform(p[i][0], p[i][1], p[i][2]);
            depth += projected[i][2];
         }

         this.faces.add(new Face(projected, u, v, u + w, v + h, depth / 4.0F, light));
      }
   }

   @Override
   public void draw() {
      CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().POSITION_TEXTURE_COLOR);
      CometRenderer.applyShaderColorUniform();
      RenderBootstrap.applyMatrixUniform();
      RenderBootstrap.getPrograms().POSITION_TEXTURE_COLOR.getSampler(0).set(this.texture);
      CometRenderer.draw(this.mesh, false);
   }
}
