package tech.templar.util.render;
import tech.templar.util.math.Shape;
import tech.templar.util.math.Triangles;
import tech.templar.render.EffectFrame;

public final class EmitUtil {
   public static final float TAU = (float) (Math.PI * 2);

   public static void emit(Shape shape, EffectFrame frame, Triangles triangles) {
      switch (shape) {
         case CLASSIC:
         default:
            break;
         case VORTEX:
            vortex(frame, triangles);
            break;
         case CONSTELLATION:
            constellation(frame, triangles);
      }
   }

   public static void ring(EffectFrame f, Triangles out, float radius, float tilt, float yaw, float phase, float opacity) {
      int segments = f.segments();
      float[] a = ringPoint(f, radius, tilt, yaw, 0.0F);

      for (int i = 1; i <= segments; i++) {
         float angle = i * (float) (Math.PI * 2) / segments;
         float[] b = ringPoint(f, radius, tilt, yaw, angle);
         float light = 0.65F + 0.35F * (float)Math.pow(0.5 + 0.5 * Math.cos(angle - phase), 3.0);
         line(f, out, a[0], a[1], a[2], b[0], b[1], b[2], opacity * light);
         a = b;
      }
   }

   public static float[] ringPoint(EffectFrame f, float radius, float tilt, float yaw, float angle) {
      float x = (float)Math.cos(angle) * radius;
      float y = (float)Math.sin(angle) * radius * (float)Math.sin(tilt);
      float z = (float)Math.sin(angle) * radius * (float)Math.cos(tilt);
      return rotate(f, x, y, z, yaw);
   }

   public static void vortex(EffectFrame f, Triangles out) {
      for (int strand = 0; strand < 2; strand++) {
         float[] previous = null;

         for (int i = 0; i <= f.segments(); i++) {
            float progress = (float)i / f.segments();
            float angle = progress * (float) (Math.PI * 2) * 1.8F + f.time() * 1.15F + strand * (float) Math.PI;
            float radius = 0.72F + 0.12F * (float)Math.sin(angle * 1.6F - f.time());
            float[] point = rotate(f, (float)Math.cos(angle) * radius, (progress - 0.5F) * 1.8F, (float)Math.sin(angle) * radius, 0.0F);
            if (previous != null) {
               float envelope = 0.25F + 0.65F * (float)Math.sin(progress * Math.PI);
               line(f, out, previous[0], previous[1], previous[2], point[0], point[1], point[2], envelope);
            }

            previous = point;
         }
      }
   }

   public static void constellation(EffectFrame f, Triangles out) {
      float[][] points = new float[8][];

      for (int i = 0; i < points.length; i++) {
         float latitude = -0.8F + i * 1.6F / 7.0F;
         float angle = i * 2.399963F + f.time() * 0.32F + f.seed() * 0.2F;
         float radius = 0.96F * (float)Math.sqrt(1.0F - latitude * latitude);
         points[i] = rotate(
            f, (float)Math.cos(angle) * radius, latitude * 0.95F + (float)Math.sin(f.time() * 1.1F + i) * 0.07F, (float)Math.sin(angle) * radius, 0.0F
         );
      }

      for (int i = 0; i < points.length; i++) {
         join(f, out, points[i], points[(i + 1) % points.length], 0.4F);
         if ((i & 1) == 0) {
            join(f, out, points[i], points[(i + 3) % points.length], 0.22F);
         }

         star(f, out, points[i][0], points[i][1], points[i][2], 0.027F + 0.008F * (float)Math.sin(f.time() * 2.0F + i), 1.0F);
      }
   }

   public static void impulse(EffectFrame f, float progress, Triangles out) {
      float opacity = (float)Math.sin(progress * Math.PI) * 0.65F;
      if (!(opacity <= 0.0F)) {
         for (int i = 0; i < 3; i++) {
            ring(f, out, 0.45F + progress * (1.5F + i * 0.2F), 0.2F + i * 1.0F, i * 1.6F, f.time(), opacity);
         }
      }
   }

   public static float[] rotate(EffectFrame f, float x, float y, float z, float yaw) {
      float cos = (float)Math.cos(yaw);
      float sin = (float)Math.sin(yaw);
      return new float[]{f.x() + (x * cos + z * sin) * f.scale(), f.y() + y * f.scale(), f.z() + (z * cos - x * sin) * f.scale()};
   }

   public static void join(EffectFrame f, Triangles out, float[] a, float[] b, float opacity) {
      line(f, out, a[0], a[1], a[2], b[0], b[1], b[2], opacity);
   }

   public static void star(EffectFrame f, Triangles out, float x, float y, float z, float radius, float alpha) {
      float length = (float)Math.sqrt(x * x + z * z);
      float rx = length > 1.0E-4F ? -z / length : 1.0F;
      float rz = length > 1.0E-4F ? x / length : 0.0F;
      float distance = (float)Math.sqrt(x * x + y * y + z * z);
      float ux = distance > 1.0E-4F ? y * rz / distance : 0.0F;
      float uy = distance > 1.0E-4F ? (z * rx - x * rz) / distance : 1.0F;
      float uz = distance > 1.0E-4F ? -y * rx / distance : 0.0F;
      float size = radius * f.scale();
      line(f, out, x - rx * size, y, z - rz * size, x + rx * size, y, z + rz * size, alpha);
      line(f, out, x - ux * size, y - uy * size, z - uz * size, x + ux * size, y + uy * size, z + uz * size, alpha);
   }

   public static void line(EffectFrame f, Triangles out, float ax, float ay, float az, float bx, float by, float bz, float opacity) {
      float dx = bx - ax;
      float dy = by - ay;
      float dz = bz - az;
      float vx = (ax + bx) * -0.5F;
      float vy = (ay + by) * -0.5F;
      float vz = (az + bz) * -0.5F;
      float nx = dy * vz - dz * vy;
      float ny = dz * vx - dx * vz;
      float nz = dx * vy - dy * vx;
      float length = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
      if (length < 1.0E-5F) {
         nx = -dz;
         ny = 0.0F;
         nz = dx;
         length = (float)Math.sqrt(nx * nx + nz * nz);
         if (length < 1.0E-5F) {
            nx = 1.0F;
            nz = 0.0F;
            ny = 0.0F;
            length = 1.0F;
         }
      }

      nx /= length;
      ny /= length;
      nz /= length;
      float width = 0.007F * f.scale() * f.lineWidth();
      float alpha = Math.clamp(opacity * f.opacity(), 0.0F, 1.0F);
      ribbon(out, ax, ay, az, bx, by, bz, nx, ny, nz, width * 5.5F, color(f.rgb(), alpha * 0.08F, 0.0F));
      ribbon(out, ax, ay, az, bx, by, bz, nx, ny, nz, width * 2.5F, color(f.rgb(), alpha * 0.22F, 0.1F));
      ribbon(out, ax, ay, az, bx, by, bz, nx, ny, nz, width, color(f.rgb(), alpha * 0.85F, 0.25F));
   }

   public static int color(int rgb, float alpha, float white) {
      int r = Math.round((rgb >>> 16 & 0xFF) * (1.0F - white) + 255.0F * white);
      int g = Math.round((rgb >>> 8 & 0xFF) * (1.0F - white) + 255.0F * white);
      int b = Math.round((rgb & 0xFF) * (1.0F - white) + 255.0F * white);
      return Math.round(alpha * 255.0F) << 24 | r << 16 | g << 8 | b;
   }

   public static void ribbon(Triangles out, float ax, float ay, float az, float bx, float by, float bz, float nx, float ny, float nz, float width, int color) {
      nx *= width;
      ny *= width;
      nz *= width;
      out.emit(ax - nx, ay - ny, az - nz, color, ax + nx, ay + ny, az + nz, color, bx + nx, by + ny, bz + nz, color);
      out.emit(ax - nx, ay - ny, az - nz, color, bx + nx, by + ny, bz + nz, color, bx - nx, by - ny, bz - nz, color);
   }
}
