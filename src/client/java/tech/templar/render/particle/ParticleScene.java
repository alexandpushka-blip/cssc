package tech.templar.render.particle;
import tech.templar.util.render.Cell;
import tech.templar.util.render.Older;
import tech.templar.util.render.Parameters;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;

public final class ParticleScene {
   public static final float TAU = (float) (Math.PI * 2);
   public final float[] origins;
   public final float[] motion;
   public final int[] groups;
   public final int[] links;
   public final ParticleBurst[] fragments;
   public final Older current = new Older();
   public final Older previous = new Older();
   public final Older older = new Older();
   public final int color;
   public final int soft;
   public final int hot;
   public final float floor;
   public final float center;
   public final float height;
   public final float speed;
   public final Parameters p;
   public final ParticleMode mode;
   public final double x;
   public final double y;
   public final double z;
   public final float boundRadius;
   public final float boundCenterY;
   public int ticks;

   public ParticleScene(
      float[] samples, float minY, float maxY, ParticleMode mode, double x, double y, double z, int color, float speed, Parameters parameters, long seed
   ) {
      if (samples.length % 3 != 0 || samples.length > 1800 || mode == null || parameters == null) {
         throw new IllegalArgumentException("Invalid kill particle scene");
      }

      if (Float.isFinite(minY) && Float.isFinite(maxY) && !(maxY < minY) && Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
         this.mode = mode;
         this.x = x;
         this.y = y;
         this.z = z;
         this.p = parameters;
         this.speed = finiteClamp(speed, 0.5F, 2.0F, 1.0F);
         this.color = color;
         this.soft = lift(color, 0.28F);
         this.hot = lift(color, 0.72F);
         this.origins = (float[])samples.clone();
         this.motion = new float[this.count() * 8];
         this.groups = new int[this.count()];
         this.center = (minY + maxY) * 0.5F;
         this.height = Math.max(0.1F, maxY - minY);
         this.floor = Math.max(0.025F, minY + 0.025F);
         SplittableRandom random = new SplittableRandom(seed);
         float extent = this.height * 0.5F;

         for (int i = 0; i < this.count(); i++) {
            int o = i * 3;
            int m = i * 8;
            float ox = this.origins[o];
            float oy = this.origins[o + 1];
            float oz = this.origins[o + 2];
            if (!Float.isFinite(ox) || !Float.isFinite(oy) || !Float.isFinite(oz)) {
               throw new IllegalArgumentException("Non-finite model sample");
            }

            extent = Math.max(extent, (float)Math.sqrt(ox * ox + (oy - this.center) * (oy - this.center) + oz * oz));
            float dy = random.nextFloat() * 2.0F - 1.0F;
            float angle = random.nextFloat() * (float) (Math.PI * 2);
            float radius = (float)Math.sqrt(Math.max(0.0F, 1.0F - dy * dy));
            this.motion[m] = (float)Math.cos(angle) * radius;
            this.motion[m + 1] = dy;
            this.motion[m + 2] = (float)Math.sin(angle) * radius;
            this.motion[m + 3] = random.nextFloat() * (float) (Math.PI * 2);
            this.motion[m + 4] = 0.021F + random.nextFloat() * 0.013F;
            this.motion[m + 5] = random.nextFloat();
            float normalizedY = clamp((oy - minY) / this.height);

            this.motion[m + 6] = switch (mode) {
               case HELIX -> 0.16F + normalizedY * 0.19F;
               case SINGULARITY -> 0.5F;
               case ASCENSION -> 0.16F + normalizedY * 0.24F;
               case FRACTURE -> 0.18F;
               case REWIND -> 0.6F + random.nextFloat() * 0.12F;
            };
            this.motion[m + 7] = (float)Math.atan2(oz, ox);
         }

         this.fragments = mode == ParticleMode.FRACTURE ? this.buildFragments(random) : new ParticleBurst[0];
         this.links = mode == ParticleMode.FRACTURE ? this.buildLinks() : new int[0];
         this.boundCenterY = this.center + (mode != ParticleMode.HELIX && mode != ParticleMode.ASCENSION ? 0.0F : this.p.rise() * 0.7F);

         this.boundRadius = extent + switch (mode) {
            case HELIX -> this.p.spread() * 0.85F + this.p.rise() * 1.1F;
            case SINGULARITY -> this.p.spread() * 2.1F;
            case ASCENSION -> this.p.spread() * 0.4F + this.p.rise() * 1.8F;
            case FRACTURE -> this.p.spread() * 1.3F + this.height * 0.5F;
            case REWIND -> this.p.spread() * 1.7F + 1.5F;
         } + 0.5F;
      } else {
         throw new IllegalArgumentException("Invalid kill particle bounds");
      }
   }

   public ParticleBurst[] buildFragments(SplittableRandom random) {
      Map<Cell, Integer> cells = new HashMap<>();
      ArrayList<ParticleBurst> result = new ArrayList<>();

      for (int i = 0; i < this.count(); i++) {
         int o = i * 3;
         Cell cell = new Cell(
            (int)Math.floor(this.origins[o] / this.p.fragmentSize()),
            (int)Math.floor(this.origins[o + 1] / this.p.fragmentSize()),
            (int)Math.floor(this.origins[o + 2] / this.p.fragmentSize())
         );
         Integer id = cells.get(cell);
         if (id == null) {
            id = result.size();
            cells.put(cell, id);
            result.add(new ParticleBurst());
         }

         this.groups[i] = id;
         ParticleBurst f = result.get(id);
         f.x = f.x + this.origins[o];
         f.y = f.y + this.origins[o + 1];
         f.z = f.z + this.origins[o + 2];
         f.count++;
      }

      for (ParticleBurst f : result) {
         f.x = f.x / f.count;
         f.y = f.y / f.count;
         f.z = f.z / f.count;
         float angle = (float)Math.atan2(f.z, f.x) + (random.nextFloat() - 0.5F) * 0.9F;
         float push = (0.38F + random.nextFloat() * 0.5F) * this.p.spread();
         f.vx = (float)Math.cos(angle) * push;
         f.vz = (float)Math.sin(angle) * push;
         f.vy = 0.3F + random.nextFloat() * 0.6F;
         f.ay = random.nextFloat() * 2.0F - 1.0F;
         float a = random.nextFloat() * (float) (Math.PI * 2);
         float radius = (float)Math.sqrt(1.0F - f.ay * f.ay);
         f.ax = (float)Math.cos(a) * radius;
         f.az = (float)Math.sin(a) * radius;
         f.spin = (random.nextBoolean() ? 1 : -1) * (1.1F + random.nextFloat() * 1.8F);
         f.release = 0.18F + random.nextFloat() * 0.1F;
      }

      for (int i = 0; i < this.count(); i++) {
         this.motion[i * 8 + 6] = result.get(this.groups[i]).release;
      }

      return result.toArray(ParticleBurst[]::new);
   }

   public int[] buildLinks() {
      int[] result = new int[this.count()];
      Arrays.fill(result, -1);

      for (int i = 0; i < this.count(); i += 3) {
         float nearest = Float.POSITIVE_INFINITY;

         for (int j = i + 1; j < this.count(); j++) {
            if (this.groups[i] == this.groups[j]) {
               int a = i * 3;
               int b = j * 3;
               float dx = this.origins[a] - this.origins[b];
               float dy = this.origins[a + 1] - this.origins[b + 1];
               float dz = this.origins[a + 2] - this.origins[b + 2];
               float distance = dx * dx + dy * dy + dz * dz;
               if (distance < nearest) {
                  nearest = distance;
                  result[i] = j;
               }
            }
         }
      }

      return result;
   }

   public int count() {
      return this.origins.length / 3;
   }

   public void tick() {
      this.ticks++;
   }

   public float time(float partial) {
      return (this.ticks + finiteClamp(partial, 0.0F, 1.0F, 0.0F)) * 0.05F * this.speed;
   }

   public boolean dead() {
      return this.time(0.0F) >= this.p.duration();
   }

   public float releaseAt(int i) {
      return this.motion[i * 8 + 6] * this.p.duration();
   }

   public void particle(int i, float time, Older out) {
      int o = i * 3;
      int m = i * 8;
      float t = finiteClamp(time / this.p.duration(), 0.0F, 1.0F, 0.0F);
      float release = this.motion[m + 6];
      float ox = this.origins[o];
      float oy = this.origins[o + 1];
      float oz = this.origins[o + 2];
      float phase = this.motion[m + 3];
      float variation = this.motion[m + 5];
      out.x = ox;
      out.y = oy;
      out.z = oz;
      out.size = this.motion[m + 4];
      out.alpha = smooth(t / 0.045F) * (1.0F - smooth((t - 0.76F) / 0.24F)) * 0.78F;
      switch (this.mode) {
         case HELIX: {
            float e = Math.max(0.0F, t - release);
            float k = smooth(e / 0.13F);
            float strand = Math.sin(phase) >= 0.0 ? 1.0F : -1.0F;
            float anglexx = this.motion[m + 7] + strand * e * smooth(e / 0.1F) * 13.0F * this.p.twist();
            float radiusx = (float)Math.hypot(ox, oz) + k * (0.08F + e * 0.78F) * this.p.spread();
            float wobble = (float)Math.sin(phase + e * 18.0F) * 0.028F * k;
            out.x = (float)Math.cos(anglexx) * (radiusx + wobble);
            out.z = (float)Math.sin(anglexx) * (radiusx + wobble);
            out.y = out.y + e * k * this.p.rise() * (1.4F + variation * 0.45F);
            break;
         }
         case SINGULARITY: {
            float k = smooth((t - 0.16F) / 0.34F);
            float scale = 1.0F - k * 0.975F;
            float anglex = k * this.p.twist() * 5.0F;
            out.x = (ox * (float)Math.cos(anglex) - oz * (float)Math.sin(anglex)) * scale;
            out.z = (ox * (float)Math.sin(anglex) + oz * (float)Math.cos(anglex)) * scale;
            out.y = this.center + (oy - this.center) * scale;
            out.alpha *= 1.0F - k * 0.82F;
            if (t > 0.5F) {
               float ex = t - 0.5F;
               float distance = (1.0F - (float)Math.exp(-ex * 5.0F)) * (1.05F + variation) * this.p.spread();
               out.x = out.x + this.motion[m] * distance;
               out.z = out.z + this.motion[m + 2] * distance;
               out.y = Math.max(this.floor, out.y + this.motion[m + 1] * distance + ex * 0.18F);
               float fadeIn = smooth(ex / 0.04F);
               out.alpha = (0.1404F + fadeIn * 0.7196F) * (1.0F - smooth(ex / 0.5F));
            }
            break;
         }
         case ASCENSION: {
            float e = Math.max(0.0F, t - release);
            float k = smooth(e / 0.16F);
            float windX = (float)Math.sin(phase + e * 9.0F) - (float)Math.sin(phase);
            float windZ = (float)Math.cos(phase + e * 7.0F) - (float)Math.cos(phase);
            out.x = out.x + windX * e * this.p.spread() * 0.14F * k;
            out.z = out.z + windZ * e * this.p.spread() * 0.14F * k;
            out.y = out.y + (e * 1.6F + e * e) * k * this.p.rise() * (0.65F + variation * 0.5F);
            out.size *= 1.0F + k * variation * 0.25F;
            break;
         }
         case FRACTURE: {
            ParticleBurst f = this.fragments[this.groups[i]];
            float e = Math.max(0.0F, t - f.release) * this.p.duration();
            float angular = f.spin * (1.0F - (float)Math.exp(-e * 1.2F)) / 1.2F;
            float c = (float)Math.cos(angular);
            float s = (float)Math.sin(angular);
            float dx = ox - f.x;
            float dy = oy - f.y;
            float dz = oz - f.z;
            float dot = f.ax * dx + f.ay * dy + f.az * dz;
            float travel = (1.0F - (float)Math.exp(-e * 0.8F)) / 0.8F;
            out.x = f.x + dx * c + (f.ay * dz - f.az * dy) * s + f.ax * dot * (1.0F - c) + f.vx * travel;
            out.z = f.z + dz * c + (f.ax * dy - f.ay * dx) * s + f.az * dot * (1.0F - c) + f.vz * travel;
            float localY = dy * c + (f.az * dx - f.ax * dz) * s + f.ay * dot * (1.0F - c);
            float land = (f.vy + (float)Math.sqrt(f.vy * f.vy + 3.2F * Math.max(0.0F, f.y - this.floor))) / 1.6F;
            float pivotY = f.y + f.vy * Math.min(e, land) - 0.8F * Math.min(e, land) * Math.min(e, land);
            if (e > land) {
               float bounce = e - land;
               pivotY = this.floor + 0.1F * (float)Math.sin(Math.min(1.0F, bounce / 0.32F) * Math.PI);
            }

            out.y = Math.max(this.floor, pivotY + localY);
            out.size *= 0.9F;
            break;
         }
         case REWIND: {
            float k = 1.0F - smooth(t / 0.38F);
            float angle = this.motion[m + 7] + k * this.p.twist() * 3.4F;
            float radius = (float)Math.hypot(ox, oz) + k * (0.8F + variation * 0.8F) * this.p.spread();
            out.x = (float)Math.cos(angle) * radius;
            out.z = (float)Math.sin(angle) * radius;
            out.y = oy + k * (this.motion[m + 1] * 0.65F + 0.75F);
            if (t > release) {
               float ex = (t - release) / (1.0F - release);
               float drift = smooth(ex);
               out.x = out.x + this.motion[m] * drift * this.p.spread() * 0.28F;
               out.z = out.z + this.motion[m + 2] * drift * this.p.spread() * 0.28F;
               out.y += drift * 0.42F;
               out.alpha = out.alpha * (1.0F - smooth(ex));
            }
         }
      }

      if (time <= 0.0F || time >= this.p.duration()) {
         out.alpha = 0.0F;
      }
   }

   public void emit(float time, ParticleSink glow) {
      if (!(time <= 0.0F) && !(time >= this.p.duration()) && this.count() != 0) {
         float t = time / this.p.duration();

         for (int i = 0; i < this.count(); i++) {
            this.particle(i, time, this.current);
            if (!(this.current.alpha < 0.008F)) {
               float a = this.current.alpha;
               float size = this.current.size;
               double px = this.x + this.current.x;
               double py = this.y + this.current.y;
               double pz = this.z + this.current.z;
               glow.point(px, py, pz, size * 3.2F, argb(this.color, a * 0.1F * this.p.glow()));
               glow.point(px, py, pz, size * 1.18F, argb(this.soft, a * 0.65F));
               glow.point(px, py, pz, size * 0.42F, argb(this.hot, a * 0.8F));
               if (this.p.trails() && (i & 1) == 0) {
                  this.particle(i, Math.max(0.0F, time - 0.045F), this.previous);
                  this.particle(i, Math.max(0.0F, time - 0.11F), this.older);
                  float dx = this.current.x - this.previous.x;
                  float dy = this.current.y - this.previous.y;
                  float dz = this.current.z - this.previous.z;
                  if (dx * dx + dy * dy + dz * dz > 4.0E-5F) {
                     glow.beam(
                        this.x + this.older.x,
                        this.y + this.older.y,
                        this.z + this.older.z,
                        this.x + this.previous.x,
                        this.y + this.previous.y,
                        this.z + this.previous.z,
                        size * 0.7F,
                        argb(this.color, a * 0.12F * this.p.glow())
                     );
                     glow.beam(
                        this.x + this.previous.x, this.y + this.previous.y, this.z + this.previous.z, px, py, pz, size * 0.35F, argb(this.soft, a * 0.4F)
                     );
                  }
               }

               if (this.mode == ParticleMode.FRACTURE && this.links[i] >= 0) {
                  this.particle(this.links[i], time, this.previous);
                  glow.beam(px, py, pz, this.x + this.previous.x, this.y + this.previous.y, this.z + this.previous.z, 0.0055F, argb(this.soft, a * 0.32F));
               }
            }
         }

         switch (this.mode) {
            case HELIX:
               this.helixRibbons(t, glow);
               break;
            case SINGULARITY:
               this.singularity(t, glow);
               break;
            case ASCENSION:
               this.ascendingEmbers(t, glow);
            case FRACTURE:
            default:
               break;
            case REWIND:
               float pulse = (1.0F - smooth(Math.abs(t - 0.4F) / 0.065F)) * 0.4F;
               if (pulse > 0.01F) {
                  glow.point(this.x, this.y + this.center, this.z, 0.15F, argb(this.soft, pulse * this.p.glow()));
               }
         }
      }
   }

   public void helixRibbons(float t, ParticleSink glow) {
      float alpha = smooth((t - 0.21F) / 0.12F) * (1.0F - smooth((t - 0.64F) / 0.3F)) * 0.23F * this.p.glow();
      if (!(alpha < 0.01F)) {
         for (int strand = -1; strand <= 1; strand += 2) {
            double ax = 0.0;
            double ay = 0.0;
            double az = 0.0;

            for (int j = 0; j <= 24; j++) {
               float u = j / 24.0F;
               float angle = strand * (u * (float) (Math.PI * 2) * 1.25F + t * 10.0F * this.p.twist());
               float radius = (0.24F + u * 0.23F) * this.p.spread();
               double bx = this.x + Math.cos(angle) * radius;
               double by = this.y + this.floor + u * (this.height + this.p.rise() * t);
               double bz = this.z + Math.sin(angle) * radius;
               if (j > 0) {
                  glow.beam(ax, ay, az, bx, by, bz, 0.009F, argb(this.color, alpha * (float)Math.sin(u * Math.PI)));
               }

               ax = bx;
               ay = by;
               az = bz;
            }
         }
      }
   }

   public void singularity(float t, ParticleSink glow) {
      float gather = smooth((t - 0.25F) / 0.25F) * (1.0F - smooth((t - 0.5F) / 0.08F));
      if (gather > 0.01F) {
         glow.point(this.x, this.y + this.center, this.z, 0.16F, argb(this.color, gather * 0.24F * this.p.glow()));
         glow.point(this.x, this.y + this.center, this.z, 0.045F, argb(this.hot, gather * 0.8F));
      }

      float e = t - 0.5F;
      if (!(e < 0.0F) && !(e > 0.23F)) {
         float alpha = (1.0F - smooth(e / 0.23F)) * 0.48F * this.p.glow();
         glow.point(this.x, this.y + this.center, this.z, 0.16F + e * 1.8F, argb(this.soft, alpha));
         float radius = (0.12F + e * 7.0F) * this.p.spread();

         for (int j = 0; j < 36; j++) {
            float a = j * (float) (Math.PI * 2) / 36.0F;
            float b = (j + 1) * (float) (Math.PI * 2) / 36.0F;
            glow.beam(
               this.x + Math.cos(a) * radius,
               this.y + this.center,
               this.z + Math.sin(a) * radius,
               this.x + Math.cos(b) * radius,
               this.y + this.center,
               this.z + Math.sin(b) * radius,
               0.012F,
               argb(this.color, alpha * 0.5F)
            );
         }
      }
   }

   public void ascendingEmbers(float t, ParticleSink glow) {
      float alpha = smooth((t - 0.22F) / 0.15F) * (1.0F - smooth((t - 0.78F) / 0.22F));

      for (int i = 0; i < Math.min(16, this.count()); i++) {
         int m = i * 8;
         float e = Math.max(0.0F, t - 0.22F);
         float a = this.motion[m + 3] + e * 2.0F;
         float radius = (0.1F + this.motion[m + 5] * 0.45F) * this.p.spread();
         double px = this.x + Math.cos(a) * radius;
         double pz = this.z + Math.sin(a) * radius;
         double py = this.y + this.center + e * this.p.rise() * (1.8F + this.motion[m + 5]);
         float flicker = 0.65F + 0.35F * (float)Math.sin(t * 21.0F + this.motion[m + 3]);
         glow.point(px, py, pz, 0.085F, argb(this.color, alpha * flicker * 0.12F * this.p.glow()));
         glow.point(px, py, pz, 0.019F, argb(this.hot, alpha * flicker * 0.75F));
      }
   }

   public static float finiteClamp(float v, float min, float max, float fallback) {
      return Float.isFinite(v) ? Math.clamp(v, min, max) : fallback;
   }

   public static float clamp(float v) {
      return Math.clamp(v, 0.0F, 1.0F);
   }

   public static float smooth(float v) {
      float t = clamp(v);
      return t * t * (3.0F - 2.0F * t);
   }

   public static int argb(int color, float a) {
      return Math.round(clamp(a) * 255.0F) << 24 | color & 16777215;
   }

   public static int lift(int color, float white) {
      int r = Math.round((color >>> 16 & 0xFF) * (1.0F - white) + 255.0F * white);
      int g = Math.round((color >>> 8 & 0xFF) * (1.0F - white) + 255.0F * white);
      int b = Math.round((color & 0xFF) * (1.0F - white) + 255.0F * white);
      return r << 16 | g << 8 | b;
   }
}
