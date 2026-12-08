package tech.templar.util.world;
import tech.templar.util.render.Flash;
import tech.templar.util.render.Iterator;
import tech.templar.render.particle.Particle;
import tech.templar.render.BlurAware;
import tech.templar.render.GhostModelBatch;
import tech.templar.render.RenderGlowingUtil;
import tech.templar.world.SpawnedPlayer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.Vec3;

public final class TotemGhostSpawn implements BlurAware {
   public static final long SHRINK1_MS = 300L;
   public static final long INFLATE_MS = 460L;
   public static final long SHRINK2_MS = 280L;
   public static final long EXPLODE_AT = 1040L;
   public static final float PRE_SCALE = 0.86F;
   public static final float PEAK_SCALE = 1.6F;
   public static final float FINAL_SCALE = 0.88888896F;
   public static final float GHOST_ALPHA = 0.85F;
   public static final int[] BURST_COLORS = new int[]{-8586240, -13447886, -16711936, -5374161, -10496, -1};
   public static final int[] BURST_STYLES = new int[]{4, 2, 0, 6};
   public static final int MAX_BURST_PARTICLES = 600;
   public final List<SpawnedPlayer> ghosts = new ArrayList<>();
   public final List<Flash> flashes = new ArrayList<>();
   public final List<Particle> burst = new ArrayList<>();
   public final PoseStack ghostMatrices = new PoseStack();
   public PlayerModel playerModel;
   public PlayerModel wideModel;
   public PlayerModel slimModel;
   public int burstCount = 120;

   public void spawn(AbstractClientPlayer player) {
      PlayerSkin skin = player.getSkin();
      if (this.ghosts.size() >= 4) {
         this.ghosts.removeFirst();
      }

      this.ghosts
         .add(
            new SpawnedPlayer(
               player.getX(),
               player.getY(),
               player.getZ(),
               player.yBodyRot,
               player.tickCount + ThreadLocalRandom.current().nextFloat() * (float) (Math.PI * 2),
               skin.body().texturePath(),
               skin.model() == PlayerModelType.SLIM,
               System.currentTimeMillis()
            )
         );
   }

   public void tick(int amount) {
      this.burstCount = Math.clamp(amount, 40, 200);
      this.tickGhosts();
      this.tickBurst();
      long now = System.currentTimeMillis();
      this.flashes.removeIf(flash -> now - flash.born > 340L);
   }

   public boolean isEmpty() {
      return this.ghosts.isEmpty() && this.flashes.isEmpty() && this.burst.isEmpty();
   }

   public void clear() {
      this.ghosts.clear();
      this.flashes.clear();
      this.recycleBurst();
   }

   public static PlayerModel bake(boolean slim) {
      return new PlayerModel(LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, slim), 64, 64).bakeRoot(), slim);
   }

   public void recycleBurst() {
      for (Particle particle : this.burst) {
         Particle.recycle(particle);
      }

      this.burst.clear();
   }

   public void tickGhosts() {
      long now = System.currentTimeMillis();
      java.util.Iterator<SpawnedPlayer> it = this.ghosts.iterator();

      while (it.hasNext()) {
         SpawnedPlayer ghost = it.next();
         if (now - ghost.born >= 1040L) {
            this.explode(ghost);
            it.remove();
         }
      }
   }

   public void tickBurst() {
      java.util.Iterator<Particle> it = this.burst.iterator();

      while (it.hasNext()) {
         Particle particle = it.next();
         particle.tickEvent(0.003F, 0.985F);
         if (particle.dead()) {
            it.remove();
            Particle.recycle(particle);
         }
      }
   }

   public void explode(SpawnedPlayer ghost) {
      double cx = ghost.x;
      double cy = ghost.y + 1.0;
      double cz = ghost.z;
      this.flashes.add(new Flash(cx, cy, cz, System.currentTimeMillis()));
      ThreadLocalRandom random = ThreadLocalRandom.current();
      int count = this.burstCount;

      for (int i = 0; i < count && this.burst.size() < 600; i++) {
         double px = cx + (random.nextDouble() - 0.5) * 0.7;
         double py = ghost.y + random.nextDouble() * 1.7;
         double pz = cz + (random.nextDouble() - 0.5) * 0.7;
         double outX = px - cx;
         double outY = py - cy;
         double outZ = pz - cz;
         double length = Math.sqrt(outX * outX + outY * outY + outZ * outZ);
         if (length < 0.001) {
            outX = 0.0;
            outY = 1.0;
            outZ = 0.0;
            length = 1.0;
         }

         double speed = (0.06 + random.nextDouble() * 0.09) / length;
         Particle particle = Particle.obtain()
            .init(
               px,
               py,
               pz,
               outX * speed + (random.nextDouble() - 0.5) * 0.02,
               outY * speed + 0.03 + random.nextDouble() * 0.03,
               outZ * speed + (random.nextDouble() - 0.5) * 0.02,
               BURST_COLORS[random.nextInt(BURST_COLORS.length)],
               0.09F + random.nextFloat() * 0.05F,
               3.2F * (0.75F + random.nextFloat() * 0.35F),
               BURST_STYLES[random.nextInt(BURST_STYLES.length)]
            );
         particle.cooldown = 0;
         this.burst.add(particle);
      }
   }

   public void render(int color, boolean glowOn) {
      if (!this.ghosts.isEmpty() || !this.flashes.isEmpty() || !this.burst.isEmpty()) {
         long now = System.currentTimeMillis();
         Vec3 cameraPos = mc.gameRenderer.mainCamera().position();
         if (!this.ghosts.isEmpty()) {
            RenderGlowingUtil.begin();
            Identifier batchSkin = null;

            for (SpawnedPlayer ghost : this.ghosts) {
               if (!(cameraPos.distanceToSqr(ghost.x, ghost.y, ghost.z) > 4096.0)) {
                  if (ghost.slim) {
                     if (this.slimModel == null) {
                        this.slimModel = bake(true);
                     }

                     this.playerModel = this.slimModel;
                  } else {
                     if (this.wideModel == null) {
                        this.wideModel = bake(false);
                     }

                     this.playerModel = this.wideModel;
                  }

                  long age = now - ghost.born;
                  float scale = scaleAt(age);
                  float fadeIn = Mth.clamp((float)age / 90.0F, 0.0F, 1.0F);
                  if (glowOn) {
                     this.emitBloomColumn(ghost, age, scale, color, fadeIn);
                  }

                  if (batchSkin != null && !batchSkin.equals(ghost.skin)) {
                     GhostModelBatch.sealGeometry();
                     GhostModelBatch.flush(batchSkin);
                     batchSkin = null;
                  }

                  if (batchSkin == null) {
                     GhostModelBatch.begin();
                     batchSkin = ghost.skin;
                  }

                  this.renderModel(ghost, age, scale, fadeIn, color, cameraPos);
               }
            }

            if (batchSkin != null) {
               GhostModelBatch.sealGeometry();
               GhostModelBatch.flush(batchSkin);
            }

            RenderGlowingUtil.flush(RenderGlowingUtil.BLOOM, false);
         }

         this.renderFlashes(now, color);
         if (!this.burst.isEmpty()) {
            float partialTicks = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            RenderGlowingUtil.renderGlowing(partialTicks, 0.85F, this.burst);
         }
      }
   }

   public static float scaleAt(long age) {
      float scale;
      if (age < 300L) {
         float t = (float)age / 300.0F;
         scale = Mth.lerp(smooth(t), 1.0F, 0.86F);
      } else if (age < 760L) {
         float t = (float)(age - 300L) / 460.0F;
         scale = Mth.lerp(easeInOutCubic(t), 0.86F, 1.6F);
      } else {
         float t = Mth.clamp((float)(age - 300L - 460L) / 280.0F, 0.0F, 1.0F);
         scale = Mth.lerp(t * t * t, 1.6F, 0.88888896F);
      }

      return scale * (1.0F + 0.012F * Mth.sin((float)age * 0.05F));
   }

   public void renderModel(SpawnedPlayer ghost, long age, float scale, float fadeIn, int color, Vec3 cameraPos) {
      float time = (float)age / 1000.0F;
      float rise = easeOutCubic((float)age / 1040.0F) * 0.12F;
      float yawSway = Mth.sin(ghost.phase + time * 5.0F) * 2.2F;
      PoseStack matrices = this.ghostMatrices;
      matrices.pushPose();
      matrices.translate(ghost.x - cameraPos.x, ghost.y - cameraPos.y + rise + (1.0F - scale) * 0.95F, ghost.z - cameraPos.z);
      matrices.scale(scale, scale, scale);
      matrices.mulPose(Axis.YP.rotationDegrees(180.0F - ghost.yaw + yawSway));
      matrices.scale(-1.0F, -1.0F, 1.0F);
      matrices.translate(0.0F, -1.501F, 0.0F);
      this.animateModel(ghost, age, time);
      float alpha = 0.85F * fadeIn;
      int r = Math.min(255, (int)((color >> 16 & 0xFF) * 0.45F + 140.0F));
      int g = Math.min(255, (int)((color >> 8 & 0xFF) * 0.45F + 140.0F));
      int b = Math.min(255, (int)((color & 0xFF) * 0.45F + 140.0F));
      int tint = Mth.clamp((int)(alpha * 255.0F), 0, 255) << 24 | r << 16 | g << 8 | b;
      this.playerModel.head.render(matrices, GhostModelBatch.CONSUMER, 15728880, 0, tint);
      this.playerModel.body.render(matrices, GhostModelBatch.CONSUMER, 15728880, 0, tint);
      this.playerModel.rightArm.render(matrices, GhostModelBatch.CONSUMER, 15728880, 0, tint);
      this.playerModel.leftArm.render(matrices, GhostModelBatch.CONSUMER, 15728880, 0, tint);
      this.playerModel.rightLeg.render(matrices, GhostModelBatch.CONSUMER, 15728880, 0, tint);
      this.playerModel.leftLeg.render(matrices, GhostModelBatch.CONSUMER, 15728880, 0, tint);
      matrices.popPose();
   }

   public void animateModel(SpawnedPlayer ghost, long age, float time) {
      this.playerModel.hat.visible = false;
      this.playerModel.leftSleeve.visible = false;
      this.playerModel.rightSleeve.visible = false;
      this.playerModel.leftPants.visible = false;
      this.playerModel.rightPants.visible = false;
      this.playerModel.jacket.visible = false;
      float inflate = smooth(Mth.clamp((float)(age - 300L) / 460.0F, 0.0F, 1.0F));
      float squeeze = smooth(Mth.clamp((float)(age - 300L - 460L) / 280.0F, 0.0F, 1.0F));
      float breathe = Mth.sin(ghost.phase + time * 9.0F) * 0.05F;
      float walk = Mth.sin(ghost.phase * 0.6662F) * 0.5F;
      float rArmX = -walk;
      float lArmX = walk;
      float rArmZ = 0.1F;
      float lArmZ = -0.1F;
      float rLegX = walk;
      float lLegX = -walk;
      float headX = 0.0F;
      float bodyX = 0.0F;
      rArmX = Mth.lerp(inflate, rArmX, -2.75F + breathe);
      lArmX = Mth.lerp(inflate, lArmX, -2.85F - breathe);
      rArmZ = Mth.lerp(inflate, rArmZ, 0.28F);
      lArmZ = Mth.lerp(inflate, lArmZ, -0.28F);
      headX = Mth.lerp(inflate, headX, -0.45F);
      rLegX = Mth.lerp(inflate, rLegX, 0.1F);
      lLegX = Mth.lerp(inflate, lLegX, -0.1F);
      rArmX = Mth.lerp(squeeze, rArmX, -1.55F);
      lArmX = Mth.lerp(squeeze, lArmX, -1.45F);
      rArmZ = Mth.lerp(squeeze, rArmZ, -0.45F);
      lArmZ = Mth.lerp(squeeze, lArmZ, 0.45F);
      headX = Mth.lerp(squeeze, headX, 0.5F);
      bodyX = Mth.lerp(squeeze, bodyX, 0.16F);
      rLegX = Mth.lerp(squeeze, rLegX, 0.24F);
      lLegX = Mth.lerp(squeeze, lLegX, 0.12F);
      this.playerModel.body.xRot = bodyX;
      this.playerModel.body.yRot = 0.0F;
      this.playerModel.body.zRot = 0.0F;
      this.playerModel.head.xRot = headX + breathe * 0.4F;
      this.playerModel.head.yRot = Mth.sin(ghost.phase + time * 4.0F) * 0.06F;
      this.playerModel.head.zRot = 0.0F;
      this.playerModel.rightArm.xRot = rArmX;
      this.playerModel.leftArm.xRot = lArmX;
      this.playerModel.rightArm.yRot = 0.0F;
      this.playerModel.leftArm.yRot = 0.0F;
      this.playerModel.rightArm.zRot = rArmZ;
      this.playerModel.leftArm.zRot = lArmZ;
      this.playerModel.rightLeg.xRot = rLegX;
      this.playerModel.leftLeg.xRot = lLegX;
      this.playerModel.rightLeg.yRot = 0.0F;
      this.playerModel.leftLeg.yRot = 0.0F;
      this.playerModel.rightLeg.zRot = -0.025F;
      this.playerModel.leftLeg.zRot = 0.025F;
   }

   public void emitBloomColumn(SpawnedPlayer ghost, long age, float scale, int color, float fadeIn) {
      float inflate = Mth.clamp((float)(age - 300L) / 460.0F, 0.0F, 1.0F);
      float squeeze = Mth.clamp((float)(age - 300L - 460L) / 280.0F, 0.0F, 1.0F);
      float pulse = 0.85F + 0.15F * Mth.sin(ghost.phase + (float)age * 0.02F);
      float boost = fadeIn * pulse * (0.45F + inflate * 0.35F + squeeze * 0.8F);
      int bright = lift(color, 0.55F);
      float bodyHeight = 1.85F * scale;
      float baseSize = 0.5F * scale;
      double baseY = ghost.y + (1.0F - scale) * 0.95F;
      int layers = 6;

      for (int i = 0; i <= layers; i++) {
         float t = (float)i / layers;
         double gy = baseY + 0.15F + t * bodyHeight;
         float halo = baseSize * (1.0F - t * 0.32F);
         RenderGlowingUtil.glowPoint(ghost.x, gy, ghost.z, halo, withAlpha(color, boost * 0.14F));
         RenderGlowingUtil.glowPoint(ghost.x, gy, ghost.z, halo * 0.55F, withAlpha(bright, boost * 0.3F));
      }
   }

   public void renderFlashes(long now, int color) {
      if (!this.flashes.isEmpty()) {
         for (int i = this.flashes.size() - 1; i >= 0; i--) {
            if (now - this.flashes.get(i).born > 340L) {
               this.flashes.remove(i);
            }
         }

         if (!this.flashes.isEmpty()) {
            RenderGlowingUtil.begin();
            int bright = lift(color, 0.6F);

            for (Flash f : this.flashes) {
               float p = (float)(now - f.born) / 340.0F;
               float fade = 1.0F - p;
               RenderGlowingUtil.glowPoint(f.x, f.y, f.z, 0.55F + p * 1.0F, withAlpha(color, 0.5F * fade));
               RenderGlowingUtil.glowPoint(f.x, f.y, f.z, 0.22F + p * 0.3F, withAlpha(bright, 0.95F * fade));
            }

            RenderGlowingUtil.flush(RenderGlowingUtil.BLOOM, false);
         }
      }
   }

   public static float smooth(float value) {
      value = Mth.clamp(value, 0.0F, 1.0F);
      return value * value * (3.0F - 2.0F * value);
   }

   public static float easeInOutCubic(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
   }

   public static float easeOutCubic(float t) {
      float u = 1.0F - Mth.clamp(t, 0.0F, 1.0F);
      return 1.0F - u * u * u;
   }

   public static int withAlpha(int color, float alpha) {
      int a = Mth.clamp((int)(alpha * 255.0F), 0, 255);
      return a << 24 | color & 16777215;
   }

   public static int lift(int color, float amount) {
      int r = (int)((color >> 16 & 0xFF) + (255 - (color >> 16 & 0xFF)) * amount);
      int g = (int)((color >> 8 & 0xFF) + (255 - (color >> 8 & 0xFF)) * amount);
      int b = (int)((color & 0xFF) + (255 - (color & 0xFF)) * amount);
      return color & 0xFF000000 | r << 16 | g << 8 | b;
   }
}
