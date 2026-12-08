package tech.templar.util.render;
import tech.templar.util.io.AssetReader;
import tech.templar.render.Clip;
import tech.templar.render.Pose;

import java.util.List;
import java.util.Locale;

public final class Animator {
   public static final float FADE_SECONDS = 0.18F;
   public final Pose pose;
   public final List<Clip> clips;
   public Clip current;
   public Clip previous;
   public float currentTime;
   public float previousTime;
   public float fadeTime = 0.18F;
   public boolean vanillaPoseRequired;

   public Animator(AssetReader rig, Pose pose) {
      this.clips = rig.animations;
      this.pose = pose;
   }

   public Pose update(float deltaSeconds, float horizontalSpeed, boolean crouching, boolean onGround, boolean attacking) {
      if (Float.isFinite(deltaSeconds) && Float.isFinite(horizontalSpeed)) {
         float delta = Math.max(0.0F, Math.min(0.25F, deltaSeconds));
         Clip target = this.select(horizontalSpeed, crouching, onGround, attacking);
         if (target != this.current) {
            this.previous = this.vanillaPoseRequired ? null : this.current;
            this.previousTime = this.currentTime;
            this.current = target;
            this.currentTime = 0.0F;
            this.fadeTime = 0.0F;
         }

         this.currentTime = advance(this.current, this.currentTime, delta);
         this.previousTime = advance(this.previous, this.previousTime, delta);
         this.fadeTime = Math.min(0.18F, this.fadeTime + delta);
         float blend = this.fadeTime / 0.18F;
         this.pose.applyAnimation(this.previous, this.previousTime, this.current, this.currentTime, blend);
         if (blend >= 1.0F) {
            this.previous = null;
         }

         return this.pose;
      } else {
         throw new IllegalArgumentException("Animation inputs must be finite");
      }
   }

   public boolean needsVanillaPose() {
      return this.vanillaPoseRequired;
   }

   public Clip select(float speed, boolean crouching, boolean onGround, boolean attacking) {
      this.vanillaPoseRequired = false;
      if (attacking) {
         Clip clip = this.find("attack", "swing", "melee");
         if (clip != null) {
            return clip;
         }

         this.vanillaPoseRequired = true;
         return null;
      } else if (!onGround) {
         Clip clip = this.find("jump", "fall", "air");
         if (clip != null) {
            return clip;
         }

         this.vanillaPoseRequired = true;
         return null;
      } else if (crouching) {
         Clip clip = this.find("crouch", "sneak");
         if (clip != null) {
            return clip;
         }

         this.vanillaPoseRequired = true;
         return null;
      } else if (speed >= 0.14F) {
         Clip clip = this.find("run", "sprint", "walk", "jog");
         if (clip != null) {
            return clip;
         }

         this.vanillaPoseRequired = true;
         return null;
      } else if (speed > 0.005F) {
         Clip clip = this.find("walk", "jog", "run", "sprint");
         if (clip != null) {
            return clip;
         }

         this.vanillaPoseRequired = true;
         return null;
      } else {
         Clip clip;
         if ((clip = this.find("idle", "stand", "breath")) != null) {
            return clip;
         }

         if (!this.clips.isEmpty()) {
            return this.clips.get(0);
         }

         this.vanillaPoseRequired = true;
         return null;
      }
   }

   public Clip find(String... tokens) {
      for (String token : tokens) {
         for (Clip clip : this.clips) {
            if (clip.name().toLowerCase(Locale.ROOT).contains(token)) {
               return clip;
            }
         }
      }

      return null;
   }

   public static float advance(Clip clip, float time, float delta) {
      return clip != null && !(clip.duration() <= 0.0F) ? (time + delta) % clip.duration() : 0.0F;
   }
}
