package tech.templar.features.module.visuals;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.base.event.Event;
import tech.templar.base.event.WorldRenderEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Size;
import tech.templar.features.module.combat.Aura;
import tech.templar.features.module.combat.KillAura;
import tech.templar.render.OnRenderUtil;
import tech.templar.render.GhostsRenderer;
import tech.templar.render.RenderGlowingUtil;
import tech.templar.render.ShapeBatch;
import tech.templar.render.Lightning;
import tech.templar.render.ScanEffectRenderer;
import tech.templar.render.TargetHitFeedback;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import tech.templar.ui.ThemeManager;
import tech.templar.util.math.Easing;
import tech.templar.util.render.Animation;

/**
 * Renders a cosmetic effect around the current target. All geometry
 * is client-side; the effect fades out on the last known target position.
 */
@ModuleInfo(
   name = "Target ESP",
   desc = "Визуальный эффект на текущей цели",
   category = Category.Visuals
)
public class TargetESP extends Module {
   public static final String GHOSTS = "Призраки";
   public static final String LIGHTNING = "Молнии";
   public static final String SCAN = "Скан";
   public static final String MARKER = "Маркер";
   public static final String RING = "Кольцо";
   public static final String CRYSTALS = "Кристаллы";
   public static final String CUBES = "Кубы";
   private static final int CRYSTAL_COUNT = 18;
   private static final int[][] CUBE_FACES = {
      {4, 7, 6, 5}, {3, 2, 6, 7}, {0, 4, 5, 1}, {0, 3, 7, 4}, {1, 5, 6, 2}, {0, 1, 2, 3}
   };
   private static final float[] CUBE_SHADES = {1.1F, 1.0F, 0.9F, 0.8F, 0.8F, 0.7F};
   private static final int[][] CRYSTAL_FACES = {
      {0, 2, 3}, {0, 3, 4}, {0, 4, 5}, {0, 5, 2},
      {1, 3, 2}, {1, 4, 3}, {1, 5, 4}, {1, 2, 5}
   };
   private static final float[] CRYSTAL_SHADES = {1.0F, 0.68F, 0.86F, 0.55F, 0.75F, 0.52F, 0.64F, 0.42F};
   private static final Identifier TARGET = Identifier.fromNamespaceAndPath("templar", "textures/images/target.png");
   private static final Identifier TARGET_2 = Identifier.fromNamespaceAndPath("templar", "textures/images/target2.png");
   private static final Identifier TARGET_3 = Identifier.fromNamespaceAndPath("templar", "textures/images/target3.png");
   private static final Identifier TARGET_4 = Identifier.fromNamespaceAndPath("templar", "textures/images/target4.png");
   private static final long HIT_BOOST_MILLIS = 500L;
   private static final double HIT_ROTATION_RADIANS = 5.0 / 3.0;

   public final ColorMode mode = new ColorMode("Режим") {
      @Override
      public void setValue(String value) {
         if ("Круг".equalsIgnoreCase(value)) {
             value = RING;
          } else if ("Lightning".equalsIgnoreCase(value)) {
             value = LIGHTNING;
           } else if ("Scan".equalsIgnoreCase(value)) {
              value = SCAN;
           } else if ("Souls".equalsIgnoreCase(value) || "Души".equalsIgnoreCase(value)
              || "Ghosts".equalsIgnoreCase(value) || "Призраки 2".equalsIgnoreCase(value)) {
              value = GHOSTS;
          }
         String selected = value;
           super.setValue(this.getValues().stream().anyMatch(option -> option.getValue().equalsIgnoreCase(selected)) ? selected : GHOSTS);
       }
          }.values(GHOSTS, LIGHTNING, SCAN, RING, MARKER, CRYSTALS, CUBES).defaultValue(GHOSTS);
   public final ColorMode markerStyle = new ColorMode("Вариант маркера")
      .values("Маркер 1", "Маркер 2", "Маркер 3", "Маркер 4").defaultValue("Маркер 1").setVisible(() -> this.mode.is(MARKER));
   public final Glow hitRed = new Glow("Покраснение при ударе").defaultValue(true);
   public final Glow lightningThroughWalls = new Glow("Молнии сквозь стены").defaultValue(false).setVisible(() -> this.mode.is(LIGHTNING));
   public final Size ringRadius = new Size("Радиус кольца").mmi(0.3F, 1.5F, 0.05F).defaultValue(0.7F).setVisible(() -> this.mode.is(RING));
   public final Size ringSpeed = new Size("Скорость кольца").mmi(0.3F, 3.0F, 0.1F).defaultValue(1.0F).setVisible(() -> this.mode.is(RING));
   public final Size cubeSize = new Size("Размер кубов").mmi(0.05F, 0.5F, 0.01F).defaultValue(0.12F).setVisible(() -> this.mode.is(CUBES));
   public final Size cubeCount = new Size("Количество кубов").mmi(8.0F, 30.0F, 1.0F).defaultValue(20.0F).setVisible(() -> this.mode.is(CUBES));

   private final Animation appear = new Animation(500L, Easing.EASE_OUT_EXPO);
   private final Animation ghostsAnimation = new Animation(350L, Easing.EASE_OUT_QUAD);
   private final GhostsRenderer ghosts = new GhostsRenderer();
   private final Animation ringAnimation = new Animation(400L, Easing.EASE_OUT_QUAD);
   private final Animation scanAnimation = new Animation(300L, Easing.EASE_OUT_QUAD);
   private final ScanEffectRenderer scan = new ScanEffectRenderer();
   private final Animation lightningAnimation = new Animation(350L, Easing.EASE_OUT_QUAD);
   private final Lightning lightning = new Lightning();
   private final TargetHitFeedback hitFeedback = new TargetHitFeedback();
   private final Animation crystalAnimation = new Animation(550L, Easing.EASE_OUT_QUAD);
   private final Quaternionf crystalOrientation = new Quaternionf();
   private final Vector3f crystalAim = new Vector3f();
   private final Vector3f crystalForward = new Vector3f();
   private final Vector3f[] crystalVertices = {
      new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()
   };
   private final float[] crystalPositions = new float[CRYSTAL_COUNT * 3];
   private final float[] crystalDepths = new float[CRYSTAL_COUNT];
   private final int[] crystalOrder = new int[CRYSTAL_COUNT];
   private final float[] crystalFaceDepths = new float[8];
   private final int[] crystalFaceOrder = new int[8];
   private final Animation cubeAnimation = new Animation(300L, Easing.EASE_OUT_SINE);
   private final Quaternionf cubeOrientation = new Quaternionf();
   private final Vector3f[] cubeVertices = {
      new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(),
      new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()
   };
   private Vec3 lastCrystalPosition;
   private float lastCrystalWidth;
   private float lastCrystalHeight;
   private Vec3 lastRingPosition;
   private float lastRingWidth;
   private float lastRingHeight;
   private float lastRingDepth;
   private double ringPhase;
   private long ringTime;
   private long lastRenderNanos;
   private LivingEntity target;
   private LivingEntity lastTarget;
   private double rotationOffset;
   private long hitRotationStart = -1L;
   private int previousHurtTime;
   private float markerAngle;
   private float markerSpeed;
   private float markerDirection = 1.0F;

   @Override
   public void onEnable() {
      super.onEnable();
      this.resetTargetEffects();
   }

   private void resetTargetEffects() {
      this.appear.setValue(0.0);
      this.ghostsAnimation.setValue(0.0);
      this.ringAnimation.setValue(0.0);
      this.scanAnimation.setValue(0.0);
      this.lightningAnimation.setValue(0.0);
      this.lightning.reset();
      this.hitFeedback.reset();
      this.resetCrystals();
      this.resetCubes();
      this.lastRingPosition = null;
      this.lastRingWidth = 0.0F;
      this.lastRingHeight = 0.0F;
      this.lastRingDepth = 0.0F;
      this.ringPhase = 0.0;
      this.ringTime = 0L;
      this.lastRenderNanos = 0L;
      this.target = null;
      this.lastTarget = null;
      this.rotationOffset = 0.0;
      this.hitRotationStart = -1L;
      this.previousHurtTime = 0;
      this.markerAngle = 0.0F;
      this.markerSpeed = 0.0F;
      this.markerDirection = 1.0F;
   }

   @Override
   public void onDisable() {
      this.target = null;
      this.lastTarget = null;
      this.lastRingPosition = null;
      this.appear.setValue(0.0);
      this.ghostsAnimation.setValue(0.0);
      this.ringAnimation.setValue(0.0);
      this.scanAnimation.setValue(0.0);
      this.scan.close();
      this.lightningAnimation.setValue(0.0);
      this.lightning.close();
      this.hitFeedback.reset();
      this.resetCrystals();
      this.resetCubes();
      this.ringTime = 0L;
      super.onDisable();
   }

   @Override
   public void onEvent(Event event) {
      if (!(event instanceof WorldRenderEvent)) {
         return;
      }
      if (mc.player == null || mc.level == null) {
         this.hitFeedback.reset();
         return;
      }

      if (this.lastTarget != null && this.lastTarget.level() != mc.level) {
         this.lastTarget = null;
         this.lastRingPosition = null;
         this.appear.setValue(0.0);
         this.ghostsAnimation.setValue(0.0);
         this.hitFeedback.reset();
         this.resetCrystals();
         this.resetCubes();
      }

      this.target = this.findTarget();
      if (this.target != null) {
         if (this.target != this.lastTarget) {
            this.previousHurtTime = 0;
            this.hitFeedback.reset();
         }
         this.lastTarget = this.target;
      }

      boolean crystals = this.mode.is(CRYSTALS);
      boolean cubes = this.mode.is(CUBES);
      boolean marker = this.mode.is(MARKER);
      boolean ghostMode = this.mode.is(GHOSTS);
      boolean ring = this.mode.is(RING);
      boolean scanning = this.mode.is(SCAN);
      boolean lightningMode = this.mode.is(LIGHTNING);
      this.appear.animate(this.target != null && marker);
      this.appear.update();
      this.ghostsAnimation.animate(ghostMode && this.target != null);
      this.ghostsAnimation.update();
      this.ringAnimation.animate(ring && this.target != null);
      this.ringAnimation.update();
      this.scanAnimation.animate(scanning && this.target != null);
      this.scanAnimation.update();
      this.lightningAnimation.animate(lightningMode && this.target != null);
      this.lightningAnimation.update();
      this.crystalAnimation.animate(crystals && this.target != null);
      this.crystalAnimation.update();
      this.cubeAnimation.animate(cubes && this.target != null);
      this.cubeAnimation.update();
      boolean hidden = cubes ? this.cubeAnimation.getValue() <= 0.001
         : crystals ? this.crystalAnimation.getValue() <= 0.001
         : ghostMode ? this.ghostsAnimation.getValue() <= 0.001
         : ring ? this.ringAnimation.getValue() <= 0.01
         : scanning ? this.scanAnimation.getValue() <= 0.01
         : lightningMode ? this.lightningAnimation.getValue() <= 0.01 : this.appear.getValue() <= 0.01;
      if (this.lastTarget == null || hidden && this.target == null) {
         if (hidden) {
            this.lastTarget = null;
            this.hitFeedback.reset();
            this.lastRingPosition = null;
            this.resetCrystals();
            this.resetCubes();
         }

         return;
      }

      long now = System.currentTimeMillis();
      long nowNanos = System.nanoTime();
      float frameDelta = this.lastRenderNanos == 0L ? 1.0F / 60.0F : Math.clamp((nowNanos - this.lastRenderNanos) / 1.0E9F, 0.0F, 0.05F);
      this.lastRenderNanos = nowNanos;
      if (!ghostMode) this.updateHitRotation(now);
      float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      Vec3 pos = OnRenderUtil.getInterpolatedPos(this.lastTarget, partial);
      float width = this.lastTarget.getBbWidth();
      float height = this.lastTarget.getBbHeight();
      float value = (float)this.appear.getValue();
      float damagePulse = this.hitFeedback.update(this.lastTarget, this.lastTarget.hurtTime,
         this.lastTarget.getHealth() + this.lastTarget.getAbsorptionAmount(), nowNanos);
      float hurt = this.hitRed.getValue() ? damagePulse : 0.0F;

      if (this.target != null) {
         AABB hitbox = this.target.getBoundingBox();
         this.lastRingPosition = pos.add(
            (hitbox.minX + hitbox.maxX) * 0.5 - this.target.getX(),
            hitbox.minY - this.target.getY(),
            (hitbox.minZ + hitbox.maxZ) * 0.5 - this.target.getZ()
         );
         this.lastRingWidth = (float)hitbox.getXsize();
         this.lastRingHeight = (float)hitbox.getYsize();
         this.lastRingDepth = (float)hitbox.getZsize();
         this.lastCrystalPosition = this.lastRingPosition;
         this.lastCrystalWidth = width;
         this.lastCrystalHeight = this.lastRingHeight;
      }

      if (ghostMode) {
         AABB bounds = this.lastTarget.getBoundingBox();
         Vec3 center = pos.add(bounds.getCenter().subtract(this.lastTarget.position()));
          this.ghosts.render(center, (float)bounds.getXsize(), (float)bounds.getYsize(), (float)bounds.getZsize(),
             (float)this.ghostsAnimation.getValue(), this.color(true, hurt));
      } else if (cubes) {
         AABB hitbox = this.lastTarget.getBoundingBox();
         Vec3 cubePos = pos.add(
            (hitbox.minX + hitbox.maxX) * 0.5 - this.lastTarget.getX(),
            hitbox.minY - this.lastTarget.getY(),
            (hitbox.minZ + hitbox.maxZ) * 0.5 - this.lastTarget.getZ()
         );
         this.renderCubes(cubePos, width, (float)hitbox.getYsize(), (float)this.cubeAnimation.getValue(), hurt);
      } else if (crystals) {
         if (this.lastCrystalPosition != null) {
             this.renderCrystals3D(this.lastCrystalPosition, this.lastCrystalWidth, this.lastCrystalHeight,
                (float)this.crystalAnimation.getValue(), hurt);
         }
      } else if (this.mode.is(RING)) {
         if (this.lastRingPosition != null) {
             this.drawRing3D(this.lastRingPosition, this.lastRingWidth, this.lastRingHeight, this.lastRingDepth,
                (float)this.ringAnimation.getValue(), hurt, now);
         }
       } else if (scanning) {
           this.scan.render(this.lastTarget, pos, partial, (float)this.scanAnimation.getValue(), this.color(true, hurt));
      } else if (lightningMode) {
         this.lightning.render(pos.x, pos.y, pos.z, height, width, mc.gameRenderer.mainCamera().position(), frameDelta,
            (float)this.lightningAnimation.getValue(), this.color(true, hurt), this.lightningThroughWalls.getValue(), null);
      } else if (marker) {
         this.renderMarker(pos, height, value, hurt);
      }
   }

   private LivingEntity findTarget() {
      Templar templar = Templar.getInstance();
      if (templar == null || templar.getModuleManager() == null) {
         return null;
      }

        KillAura killAura = templar.getModuleManager().find(KillAura.class);
        Aura aura = templar.getModuleManager().find(Aura.class);
        LivingEntity candidate = killAura != null && killAura.isEnabled() ? killAura.target : aura == null ? null : aura.target;
       if (candidate == null && mc.crosshairPickEntity instanceof LivingEntity crosshair) {
          candidate = crosshair;
       }
      if (candidate == null || candidate == mc.player || candidate instanceof ArmorStand || candidate.level() != mc.level
         || candidate.isRemoved() || !candidate.isAlive()) {
         return null;
      }

      return candidate;
   }

   private void resetCrystals() {
      this.crystalAnimation.setValue(0.0);
      this.lastCrystalPosition = null;
      this.lastCrystalWidth = 0.0F;
      this.lastCrystalHeight = 0.0F;
   }

   private void resetCubes() {
      this.cubeAnimation.setValue(0.0);
   }

   private void renderCubes(Vec3 pos, float width, float height, float value, float hurt) {
      int count = Math.round(this.cubeCount.getValue());
      float half = this.cubeSize.getValue() * 0.5F;
      int color = this.color(true, hurt);
      int alpha = (int)(255.0F * value * 0.5F);
      net.minecraft.client.Camera camera = mc.gameRenderer.mainCamera();
      Vec3 cameraPos = camera.position();
      float centerX = (float)(pos.x - cameraPos.x);
      float centerY = (float)(pos.y - cameraPos.y);
      float centerZ = (float)(pos.z - cameraPos.z);

      ShapeBatch.begin();
      for (int i = 0; i < count; i++) {
         float seed1 = this.cubeSeed(i, 0);
         float seed2 = this.cubeSeed(i, 1);
         float seed3 = this.cubeSeed(i, 2);
         double angle = i * (Math.PI * 2.0 / count) + seed1 * Math.toRadians(12.0);
         float radius = width * 0.5F + 0.25F + seed3 * 0.15F;
         float x = centerX + (float)Math.cos(angle) * radius;
         float y = centerY + seed2 * height * 1.05F;
         float z = centerZ + (float)Math.sin(angle) * radius;
         this.cubeOrientation.identity()
            .rotateX(this.cubeSeed(i, 3) * (float)(Math.PI * 2.0))
            .rotateY(this.cubeSeed(i, 4) * (float)(Math.PI * 2.0))
            .rotateZ(this.cubeSeed(i, 5) * (float)(Math.PI * 2.0));

         this.cubeVertices[0].set(-half, -half, -half).rotate(this.cubeOrientation).add(x, y, z);
         this.cubeVertices[1].set(half, -half, -half).rotate(this.cubeOrientation).add(x, y, z);
         this.cubeVertices[2].set(half, -half, half).rotate(this.cubeOrientation).add(x, y, z);
         this.cubeVertices[3].set(-half, -half, half).rotate(this.cubeOrientation).add(x, y, z);
         this.cubeVertices[4].set(-half, half, -half).rotate(this.cubeOrientation).add(x, y, z);
         this.cubeVertices[5].set(half, half, -half).rotate(this.cubeOrientation).add(x, y, z);
         this.cubeVertices[6].set(half, half, half).rotate(this.cubeOrientation).add(x, y, z);
         this.cubeVertices[7].set(-half, half, half).rotate(this.cubeOrientation).add(x, y, z);

         for (int faceIndex = 0; faceIndex < CUBE_FACES.length; faceIndex++) {
            int[] face = CUBE_FACES[faceIndex];
            Vector3f a = this.cubeVertices[face[0]];
            Vector3f b = this.cubeVertices[face[1]];
            Vector3f c = this.cubeVertices[face[2]];
            Vector3f d = this.cubeVertices[face[3]];
            int faceColor = this.withAlpha(this.shadeColor(color, CUBE_SHADES[faceIndex]), alpha);
            ShapeBatch.tri(a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, faceColor);
            ShapeBatch.tri(a.x, a.y, a.z, c.x, c.y, c.z, d.x, d.y, d.z, faceColor);
         }
      }
      ShapeBatch.flushAdditive(false);
   }

   private float cubeSeed(int index, int salt) {
      double sample = switch (salt) {
         case 0 -> Math.sin(index * 127.1 + 311.7) * 43758.5453;
         case 1 -> Math.cos(index * 269.5 + 183.3) * 24634.6345;
         case 2 -> Math.sin(index * 419.2 + 371.9) * Math.cos(index * 74.7 + 55.1) * 56453.2343;
         case 3 -> Math.cos(index * 193.7 + 17.1) * 28411.4271;
         case 4 -> Math.sin(index * 83.3 + 241.9) * 39821.6723;
         default -> Math.cos(index * 337.1 + 97.3) * Math.sin(index * 59.4 + 211.7) * 51231.8729;
      };
      return (float)(sample - Math.floor(sample));
   }

   private int shadeColor(int color, float shade) {
      int red = Math.clamp(Math.round((color >> 16 & 0xFF) * shade), 0, 255);
      int green = Math.clamp(Math.round((color >> 8 & 0xFF) * shade), 0, 255);
      int blue = Math.clamp(Math.round((color & 0xFF) * shade), 0, 255);
      return color & 0xFF000000 | red << 16 | green << 8 | blue;
   }

   private void renderCrystals3D(Vec3 pos, float width, float height, float value, float hurt) {
      float orbitScale = 1.2F - 0.5F * value;
      float radius = width * 1.65F * orbitScale;
      net.minecraft.client.Camera camera = mc.gameRenderer.mainCamera();
      Vec3 cameraPos = camera.position();
      camera.rotation().transform(this.crystalForward.set(0.0F, 0.0F, -1.0F));
      float centerX = (float)(pos.x - cameraPos.x);
      float centerY = (float)(pos.y - cameraPos.y);
      float centerZ = (float)(pos.z - cameraPos.z);
      for (int i = 0; i < CRYSTAL_COUNT; i++) {
         float angle = i * 20.0F;
         double radians = angle * (Math.PI / 180.0);
         float x = (float)Math.cos(radians) * radius;
         float y = Math.abs((float)Math.sin(angle)) * height;
         float z = (float)Math.sin(radians) * radius;
         int offset = i * 3;
         this.crystalPositions[offset] = x;
         this.crystalPositions[offset + 1] = y;
         this.crystalPositions[offset + 2] = z;
         this.crystalDepths[i] = (centerX + x) * this.crystalForward.x
            + (centerY + y) * this.crystalForward.y + (centerZ + z) * this.crystalForward.z;
      }
      this.sortByDepth(this.crystalDepths, this.crystalOrder);

      int color = this.color(true, hurt);
      int bodyColor = this.withAlpha(color, (int)(235.0F * value));
      ShapeBatch.begin();
      for (int index : this.crystalOrder) {
         int offset = index * 3;
         float x = this.crystalPositions[offset];
         float y = this.crystalPositions[offset + 1];
         float z = this.crystalPositions[offset + 2];
         this.crystalAim.set(-x, height * 0.5F - y, -z).normalize();
         this.crystalOrientation.rotationTo(0.0F, 1.0F, 0.0F, this.crystalAim.x, this.crystalAim.y, this.crystalAim.z);
         this.renderCrystalShape(centerX + x, centerY + y, centerZ + z, bodyColor);
      }
      ShapeBatch.flush(true);

      float glowBaseSize = 0.18F;
      float outerGlowSize = 0.4F;
      int outerColor = this.withAlpha(color, (int)(55.0F * value));
      int innerColor = this.withAlpha(color, (int)(125.0F * value));
      RenderGlowingUtil.begin();
      for (int i = 0; i < CRYSTAL_COUNT; i++) {
         int offset = i * 3;
         double x = pos.x + this.crystalPositions[offset];
         double y = pos.y + this.crystalPositions[offset + 1];
         double z = pos.z + this.crystalPositions[offset + 2];
         float spin = i * 20.0F;
         RenderGlowingUtil.emit(x, y, z, outerGlowSize, -spin, outerColor);
         RenderGlowingUtil.emit(x, y, z, glowBaseSize, spin, innerColor);
      }
      RenderGlowingUtil.flush(RenderGlowingUtil.BLOOM, true);
   }

   private void renderCrystalShape(float x, float y, float z, int color) {
      float w = 0.06F;
      float h = 0.2F;
      this.crystalVertices[0].set(0.0F, h, 0.0F);
      this.crystalVertices[1].set(0.0F, -h, 0.0F);
      this.crystalVertices[2].set(-w, 0.0F, -w);
      this.crystalVertices[3].set(w, 0.0F, -w);
      this.crystalVertices[4].set(w, 0.0F, w);
      this.crystalVertices[5].set(-w, 0.0F, w);
      for (Vector3f vertex : this.crystalVertices) {
         vertex.rotate(this.crystalOrientation).add(x, y, z);
      }

      for (int i = 0; i < CRYSTAL_FACES.length; i++) {
         int[] face = CRYSTAL_FACES[i];
         Vector3f a = this.crystalVertices[face[0]];
         Vector3f b = this.crystalVertices[face[1]];
         Vector3f c = this.crystalVertices[face[2]];
         this.crystalFaceDepths[i] = (a.x + b.x + c.x) * this.crystalForward.x
            + (a.y + b.y + c.y) * this.crystalForward.y + (a.z + b.z + c.z) * this.crystalForward.z;
      }
      this.sortByDepth(this.crystalFaceDepths, this.crystalFaceOrder);

      for (int index : this.crystalFaceOrder) {
         int[] face = CRYSTAL_FACES[index];
         Vector3f a = this.crystalVertices[face[0]];
         Vector3f b = this.crystalVertices[face[1]];
         Vector3f c = this.crystalVertices[face[2]];
         int faceColor = this.withAlpha(this.mix(0xFF000000, color, CRYSTAL_SHADES[index]), color >>> 24);
         ShapeBatch.tri(a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, faceColor);
      }
   }

   private void sortByDepth(float[] depths, int[] order) {
      this.sortByDepth(depths, order, order.length);
   }

   private void sortByDepth(float[] depths, int[] order, int count) {
      for (int i = 0; i < count; i++) {
         int j = i;
         while (j > 0 && depths[order[j - 1]] < depths[i]) {
            order[j] = order[j - 1];
            j--;
         }
         order[j] = i;
      }
   }

   private void drawRing3D(Vec3 pos, float width, float height, float depth, float value, float hurt, long now) {
      long frameNow = System.nanoTime();
      if (this.ringTime != 0L) {
         this.ringPhase = (this.ringPhase + (frameNow - this.ringTime) * this.ringSpeed.getValue() / 1_500_000_000.0) % 1.0;
      }
      this.ringTime = frameNow;

      double cycle = this.ringPhase * 2.0;
      boolean ascending = cycle < 1.0;
      double progress = ascending ? cycle : cycle - 1.0;
      double eased = Easing.EASE_IN_OUT_QUAD.apply(progress);
      double ringHeight = height * (ascending ? eased : 1.0 - eased);
      double orbit = frameNow / 1_180_000_000.0 * Math.PI * 2.0 + this.rotationOffset + this.hitRotation(now);
      // Keep the selected radius on a normal player, and scale each axis with the target's bounds.
      float radiusScale = this.ringRadius.getValue() / 0.6F;
      float radiusX = width * radiusScale;
      float radiusZ = depth * radiusScale;
      float effectScale = (float)Math.sqrt(width * depth) / 0.6F;
      int color = this.color(true, hurt);
      RenderGlowingUtil.begin();
      for (int arc = 0; arc < 4; arc++) {
         for (int particle = 0; particle < 15; particle++) {
            float along = particle / 14.0F;
            double angle = orbit + arc * Math.PI * 0.5 + Math.toRadians(-18.5 + 37.0 * along);
            float scatter = 1.0F - value;
            float drift = (float)Math.sin(arc * 17.0 + particle * 9.0) * 0.08F * effectScale * scatter;
            float x = (float)pos.x + (float)Math.cos(angle) * radiusX + drift;
            float z = (float)pos.z + (float)Math.sin(angle) * radiusZ - drift * 0.5F;
            float y = (float)pos.y + (float)ringHeight + (float)Math.cos(arc * 11.0 + particle * 4.0) * 0.08F * effectScale * scatter;
            float size = 0.25F * effectScale * value;
            int alpha = (int)(255.0F * value);
            RenderGlowingUtil.emit(x, y, z, size, (float)Math.toDegrees(angle), this.withAlpha(color, alpha));
         }
      }
      RenderGlowingUtil.flush(RenderGlowingUtil.BLOOM, true);
   }

   private void renderMarker(Vec3 pos, float height, float value, float hurt) {
      this.markerSpeed = Math.clamp(this.markerSpeed + 0.01F * this.markerDirection, -2.3F, 2.3F);
      if (this.markerSpeed >= 2.3F) {
         this.markerDirection = -1.0F;
      } else if (this.markerSpeed <= -2.3F) {
         this.markerDirection = 1.0F;
      }

      this.markerAngle += this.markerSpeed;
      int color = this.withAlpha(this.color(true, hurt), (int)(value * 255.0F));
      float half = 6.5F * 0.125F * value * (1.0F + 0.25F * hurt);
      RenderGlowingUtil.begin();
      RenderGlowingUtil.emit(pos.x, pos.y + height * 0.5, pos.z, half, this.markerAngle, color);
      Identifier texture = switch (this.markerStyle.getValue()) {
         case "Маркер 2" -> TARGET_2;
         case "Маркер 3" -> TARGET_3;
         case "Маркер 4" -> TARGET_4;
         default -> TARGET;
      };
      RenderGlowingUtil.flush(texture, true);
   }

   private void updateHitRotation(long now) {
      if (this.hitRotationStart >= 0L && now - this.hitRotationStart >= HIT_BOOST_MILLIS) {
         this.rotationOffset += this.hitRotation(now);
         this.hitRotationStart = -1L;
      }

      int hurtTime = this.lastTarget.hurtTime;
      if (this.target != null && hurtTime > this.previousHurtTime) {
         this.rotationOffset += this.hitRotation(now);
         this.hitRotationStart = now;
      }
      this.previousHurtTime = hurtTime;
   }

   private double hitRotation(long now) {
      if (this.hitRotationStart < 0L) {
         return 0.0;
      }

      double progress = Math.clamp((now - this.hitRotationStart) / (double)HIT_BOOST_MILLIS, 0.0, 1.0);
      // Integrate a cosine speed boost, retaining about 95 degrees after each hit.
      return Math.sin(progress * Math.PI * 0.5) * HIT_ROTATION_RADIANS;
   }

   private int color(boolean primary, float hurt) {
      int base = primary ? ThemeManager.primary() : ThemeManager.secondary();
      return TargetHitFeedback.tint(base, hurt);
   }

   private int mix(int a, int b, float t) {
      t = Math.clamp(t, 0.0F, 1.0F);
      int ar = a >> 16 & 0xFF;
      int ag = a >> 8 & 0xFF;
      int ab = a & 0xFF;
      int aa = a >>> 24 & 0xFF;
      int br = b >> 16 & 0xFF;
      int bg = b >> 8 & 0xFF;
      int bb = b & 0xFF;
      int ba = b >>> 24 & 0xFF;
      return (int)(aa + (ba - aa) * t) << 24
         | (int)(ar + (br - ar) * t) << 16
         | (int)(ag + (bg - ag) * t) << 8
         | (int)(ab + (bb - ab) * t);
   }

   private int withAlpha(int color, int alpha) {
      return Math.clamp(alpha, 0, 255) << 24 | color & 0xFFFFFF;
   }
}
