package com.ferra13671.cometrenderer.vertex.mesh;
import tech.templar.render.core.Texture;

import com.ferra13671.cometrenderer.vertex.element.VertexElementType;
import tech.templar.render.core.Color;
import tech.templar.util.render.RENDERCOLORHolder;

public final class MeshExt {
   private MeshExt() {
   }

   public static MeshBuilder f1(MeshBuilder var0, String var1, VertexElementType var2, float var3) {
      return var2 == VertexElementType.FLOAT ? var0.elementFloat(var1, var3) : var0.element(var1, var2, new Float[]{var3});
   }

   public static MeshBuilder f2(MeshBuilder var0, String var1, VertexElementType var2, float var3, float var4) {
      return var2 == VertexElementType.FLOAT ? var0.elementFloat2(var1, var3, var4) : var0.element(var1, var2, new Float[]{var3, var4});
   }

   public static MeshBuilder color(MeshBuilder var0, String var1, VertexElementType var2, Color var3) {
      return var2 == RENDERCOLORHolder.RENDER_COLOR ? var0.elementColor(var1, var3) : var0.element(var1, var2, new Color[]{var3});
   }

   public static MeshBuilder texturedQuad(
      MeshBuilder var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, Color var9
   ) {
      var0.vertex(var1, var2, 0.0F);
      f2(var0, "Texture", VertexElementType.FLOAT, var5, var6);
      color(var0, "Color", RENDERCOLORHolder.RENDER_COLOR, var9);
      var0.vertex(var1, var4, 0.0F);
      f2(var0, "Texture", VertexElementType.FLOAT, var5, var8);
      color(var0, "Color", RENDERCOLORHolder.RENDER_COLOR, var9);
      var0.vertex(var3, var4, 0.0F);
      f2(var0, "Texture", VertexElementType.FLOAT, var7, var8);
      color(var0, "Color", RENDERCOLORHolder.RENDER_COLOR, var9);
      var0.vertex(var3, var2, 0.0F);
      f2(var0, "Texture", VertexElementType.FLOAT, var7, var6);
      color(var0, "Color", RENDERCOLORHolder.RENDER_COLOR, var9);
      return var0;
   }
}
