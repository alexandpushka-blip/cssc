package tech.templar.util.render;

import net.minecraft.resources.Identifier;

public final class Boxe {
   public final float cx;
   public final float cy;
   public final float cz;
   public final float[] verts;
   public final float[] uvs;
   public final Identifier texture;
   public final int quadCount;

   public Boxe(float cx, float cy, float cz, float[] verts, float[] uvs, Identifier texture, int quadCount) {
      this.cx = cx;
      this.cy = cy;
      this.cz = cz;
      this.verts = verts;
      this.uvs = uvs;
      this.texture = texture;
      this.quadCount = quadCount;
   }
}
