package tech.templar.util.render;
import tech.templar.render.particle.Emitter;
import tech.templar.render.particle.SceneParticle;

import java.util.SplittableRandom;

public final class Scene {
   public static final float POP_AT = 1.04F;
   public final float[] origins;
   public final float[] motion;
   public final float center;
   public final boolean dissolve;
   public final int color;
   public final SceneParticle current = new SceneParticle();
   public final double x;
   public final double y;
   public final double z;
   public int ticks;

   public Scene(float[] points, float center, double x, double y, double z, int color, boolean dissolve, long seed) {
      if (points.length % 3 == 0 && points.length <= 1800) {
         this.origins = (float[])points.clone();
         this.center = center;
         this.x = x;
         this.y = y;
         this.z = z;
         this.color = color;
         this.dissolve = dissolve;
         this.motion = new float[this.count() * 7];
         SplittableRandom random = new SplittableRandom(seed);

         for (int i = 0; i < this.count(); i++) {
            int p = i * 3;
            int m = i * 7;
            float dx = points[p];
            float dy = points[p + 1] - center;
            float dz = points[p + 2];
            float length = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length < 0.001F) {
               dy = random.nextFloat() * 2.0F - 1.0F;
               float angle = random.nextFloat() * (float) (Math.PI * 2);
               float radius = (float)Math.sqrt(1.0F - dy * dy);
               dx = (float)Math.cos(angle) * radius;
               dz = (float)Math.sin(angle) * radius;
               length = 1.0F;
            }

            this.motion[m] = dx / length;
            this.motion[m + 1] = dy / length;
            this.motion[m + 2] = dz / length;
            this.motion[m + 3] = 1.6F + random.nextFloat() * 0.6F;
            this.motion[m + 4] = 0.028F + random.nextFloat() * 0.016F;
            this.motion[m + 5] = random.nextFloat() * (float) (Math.PI * 2);
            this.motion[m + 6] = 1.04F + (dissolve ? random.nextFloat() * 0.4F : 0.0F);
         }
      } else {
         throw new IllegalArgumentException("Invalid totem particle samples");
      }
   }

   public int count() {
      return this.origins.length / 3;
   }

   public void tick() {
      this.ticks++;
   }

   public float time(float partial) {
      return (this.ticks + Math.clamp(partial, 0.0F, 1.0F)) * 0.05F;
   }

   public boolean dead() {
      return this.time(0.0F) >= 3.7F;
   }

   public float scale(float t) {
      if (this.dissolve) {
         return 1.06F;
      } else if (t < 0.3F) {
         return lerp(1.08F, 1.02F, smooth(t / 0.3F));
      } else {
         return t < 0.76F ? lerp(1.02F, 1.6F, smooth((t - 0.3F) / 0.46F)) : lerp(1.6F, 0.25F, smooth((t - 0.76F) / 0.28F));
      }
   }

   public void particle(int i, float t, SceneParticle out) {
      int p = i * 3;
      int m = i * 7;
      float elapsed = t - this.motion[m + 6];
      float s = this.scale(Math.min(t, 1.04F));
      out.x = this.origins[p] * s;
      out.y = this.center + (this.origins[p + 1] - this.center) * s;
      out.z = this.origins[p + 2] * s;
      out.size = this.motion[m + 4];
      out.alpha = smooth(t / 0.1F) * 0.85F;
      if (!(elapsed < 0.0F)) {
         float progress = Math.clamp(elapsed / this.motion[m + 3], 0.0F, 1.0F);
         float travel = (1.0F - (float)Math.exp(-elapsed * 1.6F)) / 1.6F;
         float speed = this.dissolve ? 0.8F : 2.3F + 0.5F * (float)Math.sin(this.motion[m + 5]);
         out.x = out.x + this.motion[m] * travel * speed;
         out.y = out.y + (this.motion[m + 1] * travel * speed + elapsed * (this.dissolve ? 0.65F : 0.12F));
         out.z = out.z + this.motion[m + 2] * travel * speed;
         out.size *= 1.0F - progress * 0.35F;
         out.alpha = out.alpha * (1.0F - smooth(progress));
      }
   }

   public void emit(float time, boolean glow, Emitter out) {
      int bright = lift(this.color, 0.45F);
      int hot = lift(this.color, 0.82F);

      for (int i = 0; i < this.count(); i++) {
         this.particle(i, time, this.current);
         if (!(this.current.alpha < 0.01F)) {
            double px = this.x + this.current.x;
            double py = this.y + this.current.y;
            double pz = this.z + this.current.z;
            if (glow) {
               out.point(px, py, pz, this.current.size * 3.2F, argb(this.color, this.current.alpha * 0.13F));
            }

            out.point(px, py, pz, this.current.size * 1.35F, argb(bright, this.current.alpha * 0.75F));
            if (glow) {
               out.point(px, py, pz, this.current.size * 0.5F, argb(hot, this.current.alpha));
            }
         }
      }

      float flash = time - 1.04F;
      if (glow && flash >= 0.0F && flash < 0.28F) {
         float fade = 1.0F - flash / 0.28F;
         out.point(this.x, this.y + this.center, this.z, 0.22F + flash * 2.0F, argb(this.color, fade * 0.35F));
         out.point(this.x, this.y + this.center, this.z, 0.1F + flash, argb(hot, fade * 0.7F));
      }
   }

   public static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }

   public static float smooth(float value) {
      float t = Math.clamp(value, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   public static int argb(int rgb, float alpha) {
      return Math.round(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | rgb & 16777215;
   }

   public static int lift(int rgb, float white) {
      int r = Math.round((rgb >>> 16 & 0xFF) * (1.0F - white) + 255.0F * white);
      int g = Math.round((rgb >>> 8 & 0xFF) * (1.0F - white) + 255.0F * white);
      int b = Math.round((rgb & 0xFF) * (1.0F - white) + 255.0F * white);
      return r << 16 | g << 8 | b;
   }
}
