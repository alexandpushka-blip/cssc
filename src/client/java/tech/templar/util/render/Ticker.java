package tech.templar.util.render;
import tech.templar.util.script.HmiInitializer;
import tech.templar.render.particle.AdditiveParticleUtil;
import tech.templar.render.Camera;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class Ticker {
   public static final Vector3f HMI_TRANSLATION = new Vector3f();
   public static final Vector3f HMI_SCALE = new Vector3f();
   public static final Vector3f HMI_NORMAL = new Vector3f();
   public int prevAge = 0;
   public Consumer<Ticker> ticker = null;
   public String lifecycleType;
   public String space;
   public boolean dead = false;
   public boolean isBirth = true;
   public final String particleRenderType;
   public double yawPrev = 0.0;
   public double pitchPrev = 0.0;
   public double particleLifetime = 0.0;
   public double x;
   public double y;
   public double z;
   public double dx;
   public double dy;
   public double dz;
   public double alpha = 255.0;
   public double scale = 0.0;
   public double maxScale = 1.0;
   public double rx;
   public double ry;
   public double rz;
   public double drx;
   public double dry;
   public double drz;
   public boolean gravity;
   public InteractionHand hand;
   public double age = 0.0;
   public Identifier texture;
   public List<Identifier> keyframes = new ArrayList<>();
   public PoseStack p_matrices = null;
   public java.util.Iterator<Identifier> iterator;

   public Ticker(
      boolean gravity,
      double x,
      double y,
      double z,
      double dx,
      double dy,
      double dz,
      double rx,
      double ry,
      double rz,
      double drx,
      double dry,
      double drz,
      double maxScale,
      Identifier texture,
      String space,
      InteractionHand hand,
      String lifecycleType,
      String particleRenderType,
      double particleLifetime,
      double alpha,
      Consumer<Ticker> ticker
   ) {
      this.particleLifetime = particleLifetime;
      this.gravity = gravity;
      this.lifecycleType = lifecycleType;
      this.particleRenderType = particleRenderType;
      this.space = space;
      this.hand = hand;
      this.ticker = ticker;
      this.alpha = alpha;
      this.x = x;
      this.y = y;
      this.z = z;
      this.dx = dx;
      this.dy = dy;
      this.dz = dz;
      this.rx = rx;
      this.ry = ry;
      this.rz = rz;
      this.drx = drx;
      this.dry = dry;
      this.drz = drz;
      this.maxScale = maxScale;
      this.texture = texture;
      this.iterator = this.keyframes.iterator();
   }

   public Ticker(
      boolean gravity,
      double x,
      double y,
      double z,
      double dx,
      double dy,
      double dz,
      double rx,
      double ry,
      double rz,
      double drx,
      double dry,
      double drz,
      double maxScale,
      Identifier texture,
      String space,
      InteractionHand hand,
      String lifecycleType,
      String particleRenderType,
      double particleLifetime,
      double alpha
   ) {
      this.particleLifetime = particleLifetime;
      this.gravity = gravity;
      this.lifecycleType = lifecycleType;
      this.particleRenderType = particleRenderType;
      this.space = space;
      this.hand = hand;
      this.alpha = alpha;
      this.x = x;
      this.y = y;
      this.z = z;
      this.dx = dx;
      this.dy = dy;
      this.dz = dz;
      this.rx = rx;
      this.ry = ry;
      this.rz = rz;
      this.drx = drx;
      this.dry = dry;
      this.drz = drz;
      this.maxScale = maxScale;
      this.texture = texture;
      this.iterator = this.keyframes.iterator();
   }

   public Ticker(
      boolean gravity,
      double x,
      double y,
      double z,
      double dx,
      double dy,
      double dz,
      double rx,
      double ry,
      double rz,
      double drx,
      double dry,
      double drz,
      double maxScale,
      Identifier texture,
      List<Identifier> keyframes,
      String space,
      InteractionHand hand,
      String lifecycleType,
      String particleRenderType,
      double particleLifetime,
      double alpha,
      Consumer<Ticker> ticker
   ) {
      this.particleLifetime = particleLifetime;
      this.gravity = gravity;
      this.lifecycleType = lifecycleType;
      this.particleRenderType = particleRenderType;
      this.space = space;
      this.hand = hand;
      this.ticker = ticker;
      this.x = x;
      this.y = y;
      this.z = z;
      this.alpha = alpha;
      this.dx = dx;
      this.dy = dy;
      this.dz = dz;
      this.rx = rx;
      this.ry = ry;
      this.rz = rz;
      this.drx = drx;
      this.dry = dry;
      this.drz = drz;
      this.maxScale = maxScale;
      this.texture = texture;
      this.keyframes = keyframes;
      this.iterator = keyframes.iterator();
   }

   public Ticker(
      boolean gravity,
      double x,
      double y,
      double z,
      double dx,
      double dy,
      double dz,
      double rx,
      double ry,
      double rz,
      double drx,
      double dry,
      double drz,
      double maxScale,
      Identifier texture,
      String space,
      InteractionHand hand,
      String lifecycleType,
      String particleRenderType,
      double particleLifetime,
      double alpha,
      Consumer<Ticker> ticker,
      PoseStack p_matrices
   ) {
      this.particleLifetime = particleLifetime;
      this.gravity = gravity;
      this.lifecycleType = lifecycleType;
      this.particleRenderType = particleRenderType;
      this.space = space;
      this.hand = hand;
      this.ticker = ticker;
      this.x = x;
      this.y = y;
      this.z = z;
      this.alpha = alpha;
      this.dx = dx;
      this.dy = dy;
      this.dz = dz;
      this.rx = rx;
      this.ry = ry;
      this.rz = rz;
      this.drx = drx;
      this.dry = dry;
      this.drz = drz;
      this.maxScale = maxScale;
      this.texture = texture;
      this.iterator = this.keyframes.iterator();
      this.p_matrices = p_matrices;
   }

   public void tick() {
      if (!this.dead) {
         this.particleLifetime = this.particleLifetime - 0.1F * HmiInitializer.deltaTime * 30.0F;
         this.particleLifetime = Math.clamp(this.particleLifetime, 0.0, 9999.0);
         this.age = this.age + 0.1F * HmiInitializer.deltaTime * 30.0F;
         this.x = this.x + this.dx * HmiInitializer.deltaTime * 30.0;
         this.y = this.y + this.dy * HmiInitializer.deltaTime * 30.0;
         this.z = this.z + this.dz * HmiInitializer.deltaTime * 30.0;
         this.dx = this.dx * Math.pow(0.9, HmiInitializer.deltaTime * 30.0F);
         this.dy = this.dy * Math.pow(0.9, HmiInitializer.deltaTime * 30.0F);
         this.dz = this.dz * Math.pow(0.9, HmiInitializer.deltaTime * 30.0F);
         AbstractClientPlayer player = Minecraft.getInstance().player;
         double yaw = player.getYRot();
         double radians = Math.toRadians(yaw);
         double forwardX = -Math.sin(radians);
         double forwardZ = Math.cos(radians);
         Vec3 horizontalVelocity = player.getDeltaMovement();
         double value = horizontalVelocity.x * forwardX + horizontalVelocity.z * forwardZ;
         value = player.getDeltaMovement().horizontal().x * forwardZ - horizontalVelocity.z * forwardX;
         if (this.gravity) {
            this.dy = this.dy - 0.01 * HmiInitializer.deltaTime * 30.0;
         }

         this.rx = this.rx + this.drx * HmiInitializer.deltaTime * 30.0;
         this.ry = this.ry + this.dry * HmiInitializer.deltaTime * 30.0;
         this.rz = this.rz + this.drz * HmiInitializer.deltaTime * 30.0;
         if (!this.keyframes.isEmpty() && this.iterator.hasNext() && Minecraft.getInstance().player.tickCount % 4 == 0 && player.tickCount != this.prevAge) {
            this.texture = this.iterator.next();
         }

         if (this.lifecycleType == "SCALE") {
            if (!this.isBirth && this.particleLifetime == 0.0) {
               this.scale = this.scale - 0.03 * HmiInitializer.deltaTime * 30.0;
               if (this.scale <= 0.0) {
                  this.dead = true;
               }
            } else {
               this.scale = this.scale + 0.07 * HmiInitializer.deltaTime * 30.0;
               if (this.scale >= this.maxScale) {
                  this.scale = this.maxScale;
                  this.isBirth = false;
               }
            }
         } else if (this.lifecycleType == "OPACITY") {
            if (!this.isBirth && this.particleLifetime == 0.0) {
               this.alpha = this.alpha - 10.0F * HmiInitializer.deltaTime * 30.0F;
               if (this.alpha <= 0.0) {
                  this.dead = true;
                  this.alpha = 0.0;
               }
            } else {
               this.scale = this.maxScale;
               this.isBirth = false;
               this.alpha = 255.0;
            }
         } else if (this.lifecycleType == "SPAWN") {
            if (!this.isBirth && this.particleLifetime == 0.0) {
               this.dead = true;
            } else {
               this.scale = this.maxScale;
               this.isBirth = false;
            }
         } else if (this.lifecycleType == "KEYFRAME") {
            if (!this.isBirth && !this.iterator.hasNext()) {
               this.dead = true;
            } else {
               this.scale = this.maxScale;
               this.isBirth = false;
            }
         }

         if (this.ticker != null) {
            this.ticker.accept(this);
         }

         this.prevAge = player.tickCount;
      }
   }

   public void render(PoseStack matrices, SubmitNodeCollector queue, int light, AbstractClientPlayer player, float tickProgress) {
      if (!this.dead) {
         matrices.pushPose();
         matrices.translate(this.x, this.y, this.z);
         matrices.scale((float)this.scale, (float)this.scale, (float)this.scale);

         RenderType renderLayer = switch (this.particleRenderType) {
            case "ADDITIVE" -> AdditiveParticleUtil.additiveParticle(this.texture);
            case null, default -> RenderTypes.breezeWind(this.texture, 0.0F, 0.0F);
         };
         Matrix4f matrix = matrices.last().pose();
         Vector3f translation = matrix.getTranslation(HMI_TRANSLATION);
         Vector3f scale = matrix.getScale(HMI_SCALE);
         net.minecraft.client.Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
         matrix = matrix.identity().translate(translation).scale(scale).rotate(camera.rotation());
         matrix.rotateX((float)(this.rx * (float) (Math.PI / 180.0)));
         matrix.rotateY((float)(this.ry * (float) (Math.PI / 180.0)));
         matrix.rotateZ((float)(this.rz * (float) (Math.PI / 180.0)));
         Matrix3f normalMatrix = matrices.last().normal();
         if (Objects.equals(this.particleRenderType, "CUTOUT_L")) {
            light = LightCoordsUtil.lightCoordsWithEmission(15, 15);
         }

         double size = 0.5;
         double halfSize = size / 2.0;
         Vector3f normal = HMI_NORMAL.set(0.0F, 0.0F, 1.0F).mul(normalMatrix);
         float normalX = normal.x;
         float normalY = normal.y;
         float normalZ = normal.z;
         int finalLight = light;
         queue.submitCustomGeometry(
            matrices,
            renderLayer,
            (peek, vertexConsumer) -> {
               vertexConsumer.addVertex(peek, (float)halfSize, (float)halfSize, 0.0F)
                  .setColor(255, 255, 255, Math.clamp((int)this.alpha, 0, 255))
                  .setUv(1.0F, 0.0F)
                  .setOverlay(OverlayTexture.NO_OVERLAY)
                  .setLight(finalLight)
                  .setNormal(normalX, normalY, normalZ);
               vertexConsumer.addVertex(peek, (float)(-halfSize), (float)halfSize, 0.0F)
                  .setColor(255, 255, 255, Math.clamp((int)this.alpha, 0, 255))
                  .setUv(0.0F, 0.0F)
                  .setOverlay(OverlayTexture.NO_OVERLAY)
                  .setLight(finalLight)
                  .setNormal(normalX, normalY, normalZ);
               vertexConsumer.addVertex(peek, (float)(-halfSize), (float)(-halfSize), 0.0F)
                  .setColor(255, 255, 255, Math.clamp((int)this.alpha, 0, 255))
                  .setUv(0.0F, 1.0F)
                  .setOverlay(OverlayTexture.NO_OVERLAY)
                  .setLight(finalLight)
                  .setNormal(normalX, normalY, normalZ);
               vertexConsumer.addVertex(peek, (float)halfSize, (float)(-halfSize), 0.0F)
                  .setColor(255, 255, 255, Math.clamp((int)this.alpha, 0, 255))
                  .setUv(1.0F, 1.0F)
                  .setOverlay(OverlayTexture.NO_OVERLAY)
                  .setLight(finalLight)
                  .setNormal(normalX, normalY, normalZ);
            }
         );
         matrices.popPose();
      }
   }
}
