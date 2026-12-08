package tech.templar.render;

import java.util.ArrayList;
import java.util.List;

public final class ModelMeshBuilder {
   public final byte[] mask;
   public final List<ModelSurface> surfaces = new ArrayList<>();

   public ModelMeshBuilder(byte[] mask) {
      if (mask != null && mask.length != 4096) {
         throw new IllegalArgumentException("Skin alpha mask must be 64x64");
      }

      this.mask = mask;
   }

   public static List<ModelSurface> build(byte[] mask, boolean slim) {
      ModelMeshBuilder geometry = new ModelMeshBuilder(mask);
      int arm = slim ? 3 : 4;
      geometry.box(-4.0F, 0.0F, -4.0F, 8, 8, 8, 0, 0, 0.0F);
      geometry.box(-4.0F, 8.0F, -2.0F, 8, 12, 4, 16, 16, 0.0F);
      geometry.box(-4 - arm, 8.0F, -2.0F, arm, 12, 4, 40, 16, 0.0F);
      geometry.box(4.0F, 8.0F, -2.0F, arm, 12, 4, 32, 48, 0.0F);
      geometry.box(-4.0F, 20.0F, -2.0F, 4, 12, 4, 0, 16, 0.0F);
      geometry.box(0.0F, 20.0F, -2.0F, 4, 12, 4, 16, 48, 0.0F);
      geometry.box(-4.0F, 0.0F, -4.0F, 8, 8, 8, 32, 0, 0.5F);
      geometry.box(-4.0F, 8.0F, -2.0F, 8, 12, 4, 16, 32, 0.25F);
      geometry.box(-4 - arm, 8.0F, -2.0F, arm, 12, 4, 40, 32, 0.25F);
      geometry.box(4.0F, 8.0F, -2.0F, arm, 12, 4, 48, 48, 0.25F);
      geometry.box(-4.0F, 20.0F, -2.0F, 4, 12, 4, 0, 32, 0.25F);
      geometry.box(0.0F, 20.0F, -2.0F, 4, 12, 4, 0, 48, 0.25F);
      return List.copyOf(geometry.surfaces);
   }

   public void face(float[][] p, float nx, float ny, float nz, float u, float v, float w, float h, float light) {
      this.surfaces.add(new ModelSurface(p, nx, ny, nz, u, v, w, h, light));
   }

   public void box(float x, float y, float z, int w, int h, int d, int u, int v, float expand) {
      float l = x - expand;
      float r = x + w + expand;
      float t = y - expand;
      float b = y + h + expand;
      float f = z - expand;
      float k = z + d + expand;
      this.surface(new float[][]{{l, t, f}, {l, b, f}, {r, b, f}, {r, t, f}}, 0.0F, 0.0F, -1.0F, u + d, v + d, w, h, 1.0F, expand > 0.0F);
      this.surface(new float[][]{{r, t, f}, {r, b, f}, {r, b, k}, {r, t, k}}, 1.0F, 0.0F, 0.0F, u + d + w, v + d, d, h, 0.82F, expand > 0.0F);
      this.surface(new float[][]{{r, t, k}, {r, b, k}, {l, b, k}, {l, t, k}}, 0.0F, 0.0F, 1.0F, u + 2 * d + w, v + d, w, h, 0.88F, expand > 0.0F);
      this.surface(new float[][]{{l, t, k}, {l, b, k}, {l, b, f}, {l, t, f}}, -1.0F, 0.0F, 0.0F, u, v + d, d, h, 0.82F, expand > 0.0F);
      this.surface(new float[][]{{l, t, k}, {l, t, f}, {r, t, f}, {r, t, k}}, 0.0F, -1.0F, 0.0F, u + d, v, w, d, 0.94F, expand > 0.0F);
      this.surface(new float[][]{{l, b, f}, {l, b, k}, {r, b, k}, {r, b, f}}, 0.0F, 1.0F, 0.0F, u + d + w, v, w, d, 0.72F, expand > 0.0F);
   }

   public boolean opaque(int u, int v) {
      return u >= 0 && v >= 0 && u < 64 && v < 64 && (this.mask[v * 64 + u] & 255) > 16;
   }

   public static float[] point(float[][] p, float u, float v) {
      return new float[]{
         p[0][0] + (p[3][0] - p[0][0]) * u + (p[1][0] - p[0][0]) * v,
         p[0][1] + (p[3][1] - p[0][1]) * u + (p[1][1] - p[0][1]) * v,
         p[0][2] + (p[3][2] - p[0][2]) * u + (p[1][2] - p[0][2]) * v
      };
   }

   public static float[] offset(float[] p, float nx, float ny, float nz) {
      return new float[]{p[0] + nx * 0.35F, p[1] + ny * 0.35F, p[2] + nz * 0.35F};
   }

   public static float[] direction(float[] a, float[] b) {
      float x = b[0] - a[0];
      float y = b[1] - a[1];
      float z = b[2] - a[2];
      float length = (float)Math.sqrt(x * x + y * y + z * z);
      return new float[]{x / length, y / length, z / length};
   }

   public void surface(float[][] p, float nx, float ny, float nz, int u, int v, int w, int h, float light, boolean overlay) {
      if (overlay && this.mask != null) {
         float[] right = direction(p[0], p[3]);
         float[] down = direction(p[0], p[1]);

         for (int row = 0; row < h; row++) {
            for (int col = 0; col < w; col++) {
               if (this.opaque(u + col, v + row)) {
                  float[] a = point(p, (float)col / w, (float)row / h);
                  float[] b = point(p, (float)col / w, (row + 1.0F) / h);
                  float[] c = point(p, (col + 1.0F) / w, (row + 1.0F) / h);
                  float[] d = point(p, (col + 1.0F) / w, (float)row / h);
                  float[] aa = offset(a, nx, ny, nz);
                  float[] bb = offset(b, nx, ny, nz);
                  float[] cc = offset(c, nx, ny, nz);
                  float[] dd = offset(d, nx, ny, nz);
                  float tu = u + col + 0.05F;
                  float tv = v + row + 0.05F;
                  this.face(new float[][]{aa, bb, cc, dd}, nx, ny, nz, tu, tv, 0.9F, 0.9F, light);
                  float pixelU = u + col + 0.499F;
                  float pixelV = v + row + 0.499F;
                  if (col == 0 || !this.opaque(u + col - 1, v + row)) {
                     this.face(new float[][]{a, b, bb, aa}, -right[0], -right[1], -right[2], pixelU, pixelV, 0.002F, 0.002F, light * 0.82F);
                  }

                  if (col == w - 1 || !this.opaque(u + col + 1, v + row)) {
                     this.face(new float[][]{dd, cc, c, d}, right[0], right[1], right[2], pixelU, pixelV, 0.002F, 0.002F, light * 0.82F);
                  }

                  if (row == 0 || !this.opaque(u + col, v + row - 1)) {
                     this.face(new float[][]{a, aa, dd, d}, -down[0], -down[1], -down[2], pixelU, pixelV, 0.002F, 0.002F, light * 0.92F);
                  }

                  if (row == h - 1 || !this.opaque(u + col, v + row + 1)) {
                     this.face(new float[][]{bb, b, c, cc}, down[0], down[1], down[2], pixelU, pixelV, 0.002F, 0.002F, light * 0.72F);
                  }
               }
            }
         }
      } else {
         this.face(p, nx, ny, nz, u, v, w, h, light);
      }
   }
}
