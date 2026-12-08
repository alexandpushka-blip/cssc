package tech.templar.render;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import tech.templar.render.particle.MovementTrail;
import tech.templar.render.particle.MovementTrail.Point;
import tech.templar.ui.ThemeManager;

/** Theme-colored paths and separate animated motifs, with depth testing and bounded batches. */
public final class TrailsRenderer implements TrailGeometry.Sink {
   private static final int MAX_MOTIFS = 40;
   private static final int[][] CUBE_FACES = {
      {0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}
   };
   private final Point[] frame = new Point[MovementTrail.MAX_POINTS + 1];
   private final Vec3[] centers = new Vec3[MovementTrail.MAX_POINTS + 1];
   private final float[] alpha = new float[MovementTrail.MAX_POINTS + 1];
   private final float[] taper = new float[MovementTrail.MAX_POINTS + 1];
   private final int[] colors = new int[MovementTrail.MAX_POINTS + 1];
   private final TrailGeometry geometry = new TrailGeometry();
   private int count;
   private Vec3 camera;
   private double now;
   private double animation;
   private float lifetime;
   private float width;
   private float density;
   private Vec3 motifCenter;
   private Vec3 motifRight;
   private Vec3 motifUp;
   private Vec3 motifForward;
   private double motifScale;
   private int motifIndex;

    public enum Mode {
      PARTICLES("Частицы"), HELIX("Спираль"),
      TESSERACT("Тессеракт", 1.15), MOBIUS("Мёбиус", 1.20), ATOM("Атом", 1.30), LOTUS("Лотос", 1.15),
      JELLYFISH("Медузы", 1.15), RUNES("Руны", 0.85), ECLIPSE("Затмение", 1.10), TREFOIL("Трилистник", 1.20),
       FRACTAL("Фрактал", 1.10), ORIGAMI("Оригами", 1.15), PULSAR("Пульсар", 1.20), KALEIDOSCOPE("Калейдоскоп", 1.25);

        private static final Mode[] SELECTABLE_MODES = {PARTICLES, HELIX};
       public final String label;
      public final double spacing;

      Mode(String label) {
         this(label, 0.0);
      }

      Mode(String label, double spacing) {
         this.label = label;
         this.spacing = spacing;
      }

       public static String[] names() {
            return new String[]{PARTICLES.label, HELIX.label};
       }

       public static Mode from(String label) {
           // Retired trail modes safely fall back to the spiral, including saved configurations.
          for (Mode mode : SELECTABLE_MODES) {
             if (mode.label.equalsIgnoreCase(label) || mode.name().equalsIgnoreCase(label)) {
                return mode;
             }
         }
         return HELIX;
      }
   }

   public void render(List<Point> points, Mode mode, double now, float lifetime, float width,
                      float brightness, float speed, float density) {
      if (points.size() < 2 || mode == Mode.PARTICLES) {
         return;
      }
      this.now = now;
      this.animation = now * speed;
      this.lifetime = lifetime;
      this.width = width;
      this.density = Math.clamp(density, 0.5F, 2.0F);
      this.camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
      this.prepare(points, lifetime, brightness);
      try {
         if (this.count < 2) {
            return;
         }
         ShapeBatch.begin();
         RenderGlowingUtil.begin();
          switch (mode) {
             case HELIX -> this.helix();
             default -> this.motifs(mode);
         }
         ShapeBatch.flushAdditive(false);
         RenderGlowingUtil.flush(RenderGlowingUtil.BLOOM);
      } finally {
         for (int i = 0; i < this.count; i++) {
            this.frame[i] = null;
            this.centers[i] = null;
         }
         this.motifCenter = null;
      }
   }

   private void prepare(List<Point> points, float lifetime, float brightness) {
      this.count = 0;
      Point previous = null;
      for (Point point : points) {
         if (point.born() > this.now) {
            if (previous != null && this.count < this.frame.length && point.born() > previous.born()) {
               this.frame[this.count++] = previous.lerp(point, Math.clamp((this.now - previous.born()) / (point.born() - previous.born()), 0.0, 1.0));
            }
            break;
         }
         if (point.born() >= this.now - lifetime && this.count < this.frame.length) {
            this.frame[this.count++] = point;
         }
         previous = point;
      }
      for (int i = 0; i < this.count; i++) {
         Point point = this.frame[i];
         this.centers[i] = point.position().add(0.0, point.height() * 0.43, 0.0);
         float remaining = (float)Math.clamp(1.0 - (this.now - point.born()) / lifetime, 0.0, 1.0);
         float edge = smooth((float)Math.clamp((point.distance() - this.frame[0].distance()) / 0.40, 0.0, 1.0));
         float near = smooth((float)Math.clamp((this.centers[i].distanceTo(this.camera) - 0.45) / 0.75, 0.0, 1.0));
         this.alpha[i] = (float)Math.pow(remaining, 1.35) * edge * near * brightness;
         this.taper[i] = (0.10F + 0.90F * (float)Math.sqrt(remaining)) * (0.12F + edge * 0.88F);
         this.colors[i] = themeColor(point.distance() * 0.055 - this.animation * 0.004);
      }
   }

   private void helix() {
      for (int i = 1; i < this.count; i++) {
         for (int strand = 0; strand < 2; strand++) {
            Vec3 a = this.helixPoint(i - 1, strand);
            Vec3 b = this.helixPoint(i, strand);
            int rgbA = strand == 0 ? this.colors[i - 1] : themeColor(this.frame[i - 1].distance() * 0.055 + 0.35);
            int rgbB = strand == 0 ? this.colors[i] : themeColor(this.frame[i].distance() * 0.055 + 0.35);
            this.light(a, b, 0.025F * (0.6F + this.width), this.taper[i - 1], this.taper[i],
               rgbA, rgbB, this.alpha[i - 1], this.alpha[i]);
         }
      }
   }

   private Vec3 helixPoint(int index, int strand) {
      Point point = this.frame[index];
      double angle = point.distance() * 3.1 - this.animation * 0.10 + strand * Math.PI;
      double radius = this.width * 0.58 * this.taper[index];
      return this.centers[index].add(point.side().scale(Math.cos(angle) * radius)).add(0.0, Math.sin(angle) * radius, 0.0);
   }

   private void motifs(Mode mode) {
      double spacing = mode.spacing / this.density;
      int emitted = 0;
      // Keep distance cells stable as history expires, and spend the budget on the newest figures.
      for (int i = this.count - 1; i > 0 && emitted < MAX_MOTIFS; i--) {
         if (!this.marker(i, spacing)) {
            continue;
         }
         Point point = this.frame[i];
         double seed = Math.floor(point.distance() / spacing);
         double age = Math.clamp((this.now - point.born()) / this.lifetime, 0.0, 1.0);
         Vec3 forward = this.tangent(i);
         Vec3 side = point.side().subtract(forward.scale(point.side().dot(forward)));
         if (side.lengthSqr() < 1.0E-6) {
            side = (Math.abs(forward.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).cross(forward);
         }
         side = side.normalize();
         this.motifUp = side.cross(forward).normalize();
         if (this.motifUp.y < -1.0E-4) {
            side = side.scale(-1.0);
            this.motifUp = this.motifUp.scale(-1.0);
         }
         double yaw = 1.05 + Math.sin(seed * 2.39) * 0.25;
         this.motifRight = side.scale(Math.cos(yaw)).add(forward.scale(Math.sin(yaw)));
         this.motifForward = forward.scale(Math.cos(yaw)).subtract(side.scale(Math.sin(yaw)));
         this.motifCenter = this.centers[i];
         this.motifScale = (0.16 + this.width * 0.42) * this.taper[i];
         this.motifIndex = i;
         this.geometry.emit(mode, this.animation * 0.045, seed, age, this);
         emitted++;
      }
   }

   private Vec3 world(Vec3 local) {
      return new Vec3(
         this.motifCenter.x + (this.motifRight.x * local.x + this.motifUp.x * local.y + this.motifForward.x * local.z) * this.motifScale,
         this.motifCenter.y + (this.motifRight.y * local.x + this.motifUp.y * local.y + this.motifForward.y * local.z) * this.motifScale,
         this.motifCenter.z + (this.motifRight.z * local.x + this.motifUp.z * local.y + this.motifForward.z * local.z) * this.motifScale
      );
   }

   @Override
   public void line(Vec3 a, Vec3 b, float thickness, float opacity) {
      int i = this.motifIndex;
      float alpha = this.alpha[i] * opacity;
      this.light(this.world(a), this.world(b), (float)(thickness * this.motifScale), 1, 1,
         this.colors[i], this.colors[i], alpha, alpha);
   }

   @Override
   public void face(Vec3 a, Vec3 b, Vec3 c, float opacity) {
      int color = this.argb(this.motifIndex, opacity);
      this.triangle(this.world(a), color, this.world(b), color, this.world(c), color);
   }

   private Vec3 tangent(int index) {
      Vec3 direction = this.centers[Math.min(this.count - 1, index + 1)]
         .subtract(this.centers[Math.max(0, index - 1)]);
      if (direction.lengthSqr() < 1.0E-8) {
         Vec3 side = this.frame[index].side();
         return new Vec3(side.z, 0.0, -side.x);
      }
      return direction.normalize();
   }

   private boolean marker(int index, double spacing) {
      return this.alpha[index] > 0.01F && cell(this.frame[index - 1], spacing) != cell(this.frame[index], spacing);
   }

   private void beam(Vec3 a, Vec3 b, float half, int ia, int ib, float opacity) {
      this.light(a, b, half, this.taper[ia], this.taper[ib], this.colors[ia], this.colors[ib], this.alpha[ia] * opacity, this.alpha[ib] * opacity);
   }

   private void light(Vec3 a, Vec3 b, float half, float taperA, float taperB, int rgbA, int rgbB, float alphaA, float alphaB) {
      if (alphaA < 0.002F && alphaB < 0.002F || a.distanceToSqr(b) < 1.0E-9) {
         return;
      }
      if (RenderGlowingUtil.quadCount + 3 > RenderGlowingUtil.MAX_QUADS) {
         RenderGlowingUtil.flush(RenderGlowingUtil.BLOOM);
      }
      RenderGlowingUtil.glowBeamTapered(a.x, a.y, a.z, b.x, b.y, b.z, half * 4.0F * taperA, half * 4.0F * taperB,
         RenderGlowingUtil.withAlpha(rgbA, alphaA * 0.10F), RenderGlowingUtil.withAlpha(rgbB, alphaB * 0.10F));
      RenderGlowingUtil.glowBeamTapered(a.x, a.y, a.z, b.x, b.y, b.z, half * 1.8F * taperA, half * 1.8F * taperB,
         RenderGlowingUtil.withAlpha(rgbA, alphaA * 0.38F), RenderGlowingUtil.withAlpha(rgbB, alphaB * 0.38F));
      RenderGlowingUtil.glowBeamTapered(a.x, a.y, a.z, b.x, b.y, b.z, half * 0.45F * taperA, half * 0.45F * taperB,
         RenderGlowingUtil.withAlpha(ThemeManager.mix(rgbA, 0xFFFFFFFF, 0.65F), alphaA),
         RenderGlowingUtil.withAlpha(ThemeManager.mix(rgbB, 0xFFFFFFFF, 0.65F), alphaB));
   }

   private int argb(int index, float opacity) {
      return RenderGlowingUtil.withAlpha(this.colors[index], this.alpha[index] * opacity);
   }

   private void quad(Vec3 a, int ca, Vec3 b, int cb, Vec3 c, int cc, Vec3 d, int cd) {
      this.triangle(a, ca, b, cb, c, cc);
      this.triangle(a, ca, c, cc, d, cd);
   }

   private void triangle(Vec3 a, int ca, Vec3 b, int cb, Vec3 c, int cc) {
      if (!ShapeBatch.hasCapacity(3)) {
         ShapeBatch.flushAdditive(false);
      }
      ShapeBatch.tri((float)(a.x - this.camera.x), (float)(a.y - this.camera.y), (float)(a.z - this.camera.z), ca,
         (float)(b.x - this.camera.x), (float)(b.y - this.camera.y), (float)(b.z - this.camera.z), cb,
         (float)(c.x - this.camera.x), (float)(c.y - this.camera.y), (float)(c.z - this.camera.z), cc);
   }

   private static long cell(Point point, double spacing) {
      return (long)Math.floor(point.distance() / spacing);
   }

   private static float smooth(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static int themeColor(double phase) {
      return ThemeManager.mix(ThemeManager.primary(), ThemeManager.secondary(), 0.5F + 0.5F * (float)Math.sin(phase * Math.PI * 2.0));
   }
}
