package tech.templar.util.render;
import tech.templar.render.core.Mesh;
import tech.templar.render.particle.BeamParticleSink;
import tech.templar.render.particle.DissolveParticle;
import tech.templar.render.particle.Dots;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.SplittableRandom;

public final class Dissolve {
   public final Mesh mesh;
   public final DissolveStyle style;
   public final double x;
   public final double y;
   public final double z;
   public final int color;
   public final float speed;
   public final float spread;
   public final float center;
   public final float height;
   public final Dots[] dots;
   public final DissolveParticle current = new DissolveParticle();
   public final DissolveParticle previous = new DissolveParticle();
   public int ticks;

   public Dissolve(Mesh mesh, DissolveStyle style, double x, double y, double z, int color, int count, float speed, float spread, long seed) {
      this.mesh = mesh;
      this.style = style;
      this.x = x;
      this.y = y;
      this.z = z;
      this.color = color;
      this.speed = Math.clamp(speed, 0.5F, 2.0F);
      this.spread = Math.clamp(spread, 0.5F, 2.5F);
      this.center = (mesh.minY + mesh.maxY) * 0.5F;
      this.height = Math.max(0.1F, mesh.maxY - mesh.minY);
      this.dots = new Dots[Math.clamp(count, 0, 600)];
      SplittableRandom random = new SplittableRandom(seed);

      for (int i = 0; i < this.dots.length; i++) {
         Origin origin = mesh.sample(random);
         float dy = random.nextFloat() * 2.0F - 1.0F;
         float angle = random.nextFloat() * (float) (Math.PI * 2);
         float radius = (float)Math.sqrt(1.0F - dy * dy);
         float normalizedY = Math.clamp((origin.y() - mesh.minY) / this.height, 0.0F, 1.0F);

         float release = switch (style) {
            case RADIAL -> 0.3F + random.nextFloat() * 0.08F;
            case LAYERS -> 0.3F + (1.0F - normalizedY) * 1.35F;
            case VORTEX -> 0.25F + (1.0F - normalizedY) * 0.8F;
            case ASH -> 0.3F + normalizedY * 1.1F;
            case NOVA -> 0.65F;
         };
         this.dots[i] = new Dots(
            origin,
            (float)Math.cos(angle) * radius,
            dy,
            (float)Math.sin(angle) * radius,
            release,
            1.5F + random.nextFloat() * 0.6F,
            0.038F + random.nextFloat() * 0.024F,
            angle,
            1.6F + random.nextFloat() * 1.2F
         );
      }
   }

   public int particleCount() {
      return this.dots.length;
   }

   public void tick() {
      this.ticks++;
   }

   public float time(float partial) {
      return (this.ticks + Math.clamp(partial, 0.0F, 1.0F)) * 0.05F * this.speed;
   }

   public boolean dead() {
      return this.time(0.0F) >= 3.8F;
   }

   public float releaseAt(int i) {
      return this.dots[i].release();
   }

   public float originY(int i) {
      return this.dots[i].origin().y();
   }

   public float modelAlpha(float t) {
      return switch (this.style) {
         case RADIAL -> 0.75F * (1.0F - smooth((t - 0.25F) / 0.35F));
         case LAYERS -> 0.82F * (t < 1.65F ? 1 : 0);
         case VORTEX -> 0.7F * (t < 1.05F ? 1 : 0);
         case ASH -> 0.66F * (t < 1.4F ? 1 : 0);
         case NOVA -> 0.85F * (1.0F - smooth((t - 0.5F) / 0.15F));
      };
   }

   public void emitModel(VertexConsumer out, float t, double cameraX, double cameraY, double cameraZ) {
      float alpha = this.modelAlpha(t);
      if (!(alpha <= 0.01F)) {
         float lower = this.mesh.minY;
         float upper = this.mesh.maxY;
         if (this.style == DissolveStyle.LAYERS) {
            upper -= this.height * Math.clamp((t - 0.3F) / 1.35F, 0.0F, 1.0F);
         }

         if (this.style == DissolveStyle.VORTEX) {
            upper -= this.height * Math.clamp((t - 0.25F) / 0.8F, 0.0F, 1.0F);
         }

         if (this.style == DissolveStyle.ASH) {
            lower += this.height * Math.clamp((t - 0.3F) / 1.1F, 0.0F, 1.0F);
         }

         float scale = this.style == DissolveStyle.NOVA ? 1.0F - smooth(t / 0.65F) * 0.92F : 1.0F;
         this.mesh.emit(out, this.x - cameraX, this.y - cameraY, this.z - cameraZ, lower, upper, scale, argb(lift(this.color, 0.32F), alpha));
      }
   }

   public void particle(int i, float t, DissolveParticle out) {
      Dots dot = this.dots[i];
      Origin origin = dot.origin();
      out.x = origin.x();
      out.y = origin.y();
      out.z = origin.z();
      out.size = dot.size();
      float elapsed = t - dot.release();
      if (elapsed < 0.0F) {
         out.alpha = Math.min(1.0F, t / 0.12F) * (this.style == DissolveStyle.LAYERS ? 0.32F : 0.16F);
         if (this.style == DissolveStyle.NOVA) {
            float scale = 1.0F - smooth(t / 0.65F) * 0.92F;
            out.x *= scale;
            out.z *= scale;
            out.y = this.center + (origin.y() - this.center) * scale;
            out.alpha = 0.5F * Math.min(1.0F, t / 0.12F);
         }
      } else {
         float progress = Math.clamp(elapsed / dot.life(), 0.0F, 1.0F);
         out.alpha = (1.0F - smooth(progress)) * 0.95F;
         out.size *= 1.0F - progress * 0.35F;
         float travel = (1.0F - (float)Math.exp(-elapsed * 1.5F)) * dot.speed() * this.spread / 1.5F;
         switch (this.style) {
            case RADIAL:
               out.x = out.x + dot.dx() * travel;
               out.y = out.y + dot.dy() * travel;
               out.z = out.z + dot.dz() * travel;
               break;
            case LAYERS:
               out.x = out.x + dot.dx() * elapsed * 0.16F * this.spread;
               out.z = out.z + dot.dz() * elapsed * 0.16F * this.spread;
               out.y = out.y + (elapsed * (1.2F + dot.speed() * 0.2F) + elapsed * elapsed * 0.28F);
               break;
            case VORTEX:
               float angle = (float)Math.atan2(origin.z(), origin.x()) + elapsed * 4.2F;
               float radius = (float)Math.hypot(origin.x(), origin.z()) + travel * 0.48F;
               out.x = (float)Math.cos(angle) * radius;
               out.z = (float)Math.sin(angle) * radius;
               out.y += elapsed * 1.3F;
               break;
            case ASH:
               out.x = out.x + elapsed * (0.7F + dot.speed() * 0.2F) * this.spread;
               out.z = out.z + (float)Math.sin(elapsed * 2.0F + dot.phase()) * elapsed * 0.18F;
               out.y = Math.max(this.mesh.minY + 0.025F, origin.y() - elapsed * 0.25F - elapsed * elapsed * 0.65F);
               out.alpha *= 0.65F;
               break;
            case NOVA:
               out.x = origin.x() * 0.08F + dot.dx() * travel * 1.6F;
               out.y = this.center + (origin.y() - this.center) * 0.08F + dot.dy() * travel * 1.6F;
               out.z = origin.z() * 0.08F + dot.dz() * travel * 1.6F;
         }
      }
   }

   public void emitParticles(float t, BeamParticleSink glow) {
      int soft = this.style == DissolveStyle.ASH ? lift(this.color, 0.45F) : this.color;
      int hot = lift(this.color, 0.8F);

      for (int i = 0; i < this.dots.length; i++) {
         this.particle(i, t, this.current);
         if (!(this.current.alpha < 0.01F)) {
            double px = this.x + this.current.x;
            double py = this.y + this.current.y;
            double pz = this.z + this.current.z;
            glow.point(px, py, pz, this.current.size * 3.6F, argb(soft, this.current.alpha * 0.12F));
            glow.point(px, py, pz, this.current.size * 1.7F, argb(lift(soft, 0.3F), this.current.alpha * 0.4F));
            glow.point(px, py, pz, this.current.size * 0.55F, argb(hot, this.current.alpha));
            if (this.style == DissolveStyle.NOVA && t > 0.65F) {
               this.particle(i, Math.max(0.65F, t - 0.045F), this.previous);
               glow.beam(
                  this.x + this.previous.x, this.y + this.previous.y, this.z + this.previous.z, px, py, pz, 0.018F, argb(hot, this.current.alpha * 0.55F)
               );
            }
         }
      }

      if (this.style == DissolveStyle.NOVA) {
         this.novaFlash(t, glow);
      }
   }

   public void novaFlash(float t, BeamParticleSink glow) {
      float elapsed = t - 0.65F;
      if (elapsed >= 0.0F && elapsed < 0.25F) {
         glow.point(this.x, this.y + this.center, this.z, 0.25F + elapsed * 3.5F, argb(lift(this.color, 0.8F), (1.0F - elapsed / 0.25F) * 0.95F));
      }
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
