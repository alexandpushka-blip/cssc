package tech.templar.util.world;
import tech.templar.util.math.Easing;
import tech.templar.util.render.Animation;
import tech.templar.render.BoxRenderQueue;

import net.minecraft.core.BlockPos;

public class Queue {
   public static final long PLACE_LIFE_MS = 560L;
   public static final float PLACE_IN = 0.26F;
   public static final float PLACE_HOLD_END = 0.5F;
   public static final float PLACE_ECHO_SCALE = 0.26F;
   public static final float MINING_MIN_SCALE = 0.18F;
   public static final long POP_MS = 240L;
   public static final long CANCEL_MS = 300L;
   public static final float POP_SCALE = 1.4F;
   public static final float CANCEL_SCALE = 0.32F;
   public static final double PROGRESS_BLEND_RATE = 18.0;
   public final BlockPos blockPos;
   public final Animation animation;
   public final float r;
   public final float g;
   public final float b;
   public final boolean mining;
   public boolean fading;
   public boolean finishing;
   public float targetProgress;
   public float renderProgress;
   public float popStartScale = 0.18F;
   public long lastFrameNanos;
   public long lastMiningTouchNanos;

   public Queue(BlockPos blockPos, float r, float g, float b) {
      this(blockPos, r, g, b, true, false);
   }

   public Queue(BlockPos blockPos, float r, float g, float b, boolean fading, boolean mining) {
      this.blockPos = blockPos.immutable();
      this.r = r;
      this.g = g;
      this.b = b;
      this.fading = fading;
      this.mining = mining;
      this.animation = mining ? new Animation(300L, Easing.LINEAR) : new Animation(560L, Easing.LINEAR);
      this.animation.setValue(1.0);
      this.lastMiningTouchNanos = System.nanoTime();
   }

   public static Queue mining(BlockPos pos) {
      return new Queue(pos, 1.0F, 0.32F, 0.1F, false, true);
   }

   public void updateFrame(long nowNanos) {
      if (this.lastFrameNanos == 0L) {
         this.lastFrameNanos = nowNanos;
      }

      double seconds = Math.min(0.05, Math.max(0.0, (nowNanos - this.lastFrameNanos) / 1.0E9));
      this.lastFrameNanos = nowNanos;
      if (this.fading) {
         this.animation.animate(0.0);
         this.animation.update();
      }

      if (this.mining) {
         if (!this.fading && nowNanos - this.lastMiningTouchNanos > 1000000000L) {
            this.cancelMining();
         }

         float blend = (float)(1.0 - Math.exp(-seconds * 18.0));
         this.renderProgress = this.renderProgress + (this.targetProgress - this.renderProgress) * blend;
         if (this.finishing && this.renderProgress > 0.985F) {
            this.renderProgress = 1.0F;
         }
      }
   }

   public void setMiningProgress(float progress) {
      if (this.mining && !this.finishing) {
         this.lastMiningTouchNanos = System.nanoTime();
         this.targetProgress = Math.max(this.targetProgress, Math.clamp(progress, 0.0F, 1.0F));
      }
   }

   public void finishMining() {
      if (this.mining) {
         this.popStartScale = BoxRenderQueue.lerp(0.18F, 1.0F, this.renderProgress);
         this.finishing = true;
         this.fading = true;
         this.animation.setDuration(240L);
         this.animation.setEasing(Easing.LINEAR);
         this.animation.setValue(1.0);
      }
   }

   public void cancelMining() {
      if (this.mining) {
         this.fading = true;
         this.animation.setDuration(300L);
         this.animation.setEasing(Easing.LINEAR);
         this.animation.setValue(1.0);
      }
   }

   public void renderPlacement(float cx, float cy, float cz) {
      float life = (float)(1.0 - this.animation.getValue());
      float scale;
      float alpha;
      if (life < 0.26F) {
         float t = life / 0.26F;
         scale = 0.1F + 0.9F * BoxRenderQueue.easeOutBack(t);
         alpha = BoxRenderQueue.easeOutCubic(t);
      } else if (life < 0.5F) {
         scale = 1.0F;
         alpha = 1.0F;
      } else {
         float t = (life - 0.5F) / 0.5F;
         scale = 1.0F + 0.26F * BoxRenderQueue.easeOutCubic(t);
         alpha = BoxRenderQueue.smoothFade(t);
      }

      BoxRenderQueue.drawBox(cx, cy, cz, scale, alpha, this.r, this.g, this.b);
   }

   public void renderMining(float cx, float cy, float cz) {
      if (this.fading) {
         float t = (float)(1.0 - this.animation.getValue());
         float alpha = BoxRenderQueue.smoothFade(t);
         if (this.finishing) {
            float scale = BoxRenderQueue.lerp(this.popStartScale, 1.4F, BoxRenderQueue.easeOutCubic(t));
            BoxRenderQueue.drawBox(cx, cy, cz, scale, alpha, 1.0F, 0.85F, 0.35F);
         } else {
            float currentScale = BoxRenderQueue.lerp(0.18F, 1.0F, this.renderProgress);
            float scale = BoxRenderQueue.lerp(currentScale, 0.32F, t);
            BoxRenderQueue.drawBox(cx, cy, cz, scale, alpha, 1.0F, 0.45F, 0.2F);
         }
      } else {
         float progress = this.renderProgress;
         float scale = BoxRenderQueue.lerp(1.0F, 0.18F, progress);
         float cg = BoxRenderQueue.lerp(0.16F, 0.78F, progress);
         float cb = BoxRenderQueue.lerp(0.05F, 0.22F, progress);
         BoxRenderQueue.drawBox(cx, cy, cz, scale, 1.0F, 1.0F, cg, cb);
      }
   }

   public BlockPos getBlockPos() {
      return this.blockPos;
   }

   public Animation getAnimation() {
      return this.animation;
   }

   public boolean isFading() {
      return this.fading;
   }

   public boolean isMining() {
      return this.mining;
   }
}
