package tech.templar.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.system.MemoryStack;
import tech.templar.util.render.UiFramebuffer;

/** Four hit reactions: actual body deformation, procedural lightning, a dent and a shader vortex. */
public final class HitEffectRenderer {
   public static final HitEffectRenderer INSTANCE = new HitEffectRenderer(true);
   private static final int MAX_EFFECTS = 24;
   private static final int MAX_LIGHTNING = 8;
   private static final int LIGHTNING_UBO_SIZE = 544;
   private static final Map<LivingEntityRenderState, Effect> PREPARED = new IdentityHashMap<>();
   private static final Identifier LIGHTNING_SHADER = Identifier.fromNamespaceAndPath("templar", "core/hit_lightning");
   private static final RenderPipeline LIGHTNING_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/hit_lightning"))
         .withVertexShader(LIGHTNING_SHADER)
         .withFragmentShader(LIGHTNING_SHADER)
         .withBindGroupLayout(BindGroupLayout.builder()
            .withSampler("Sampler0")
            .withSampler("Sampler1")
            .withUniform("HitLightningData", UniformType.UNIFORM_BUFFER)
            .build())
         .withColorTargetState(new ColorTargetState(Optional.empty(), GpuFormat.RGBA8_UNORM, 15))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );

   public enum Mode {
      SQUISH("Жмяк"), LIGHTNING("Молния"), DENT("Искажение"), RESONANCE("Резонансная воронка");

      public final String label;

      Mode(String label) {
         this.label = label;
      }

      public static String[] labels() {
         Mode[] values = values();
         String[] labels = new String[values.length];
         for (int i = 0; i < values.length; i++) labels[i] = values[i].label;
         return labels;
      }

      public static Mode from(String label) {
         for (Mode mode : values()) {
            if (mode.label.equalsIgnoreCase(label) || mode.name().equalsIgnoreCase(label)) return mode;
         }
         return SQUISH;
      }
   }

   private final ArrayList<Effect> effects = new ArrayList<>();
   private final boolean bodyTransforms;
   private TextureTarget lightningScene;
   private GpuBuffer lightningData;
   private boolean lightningBroken;

   public HitEffectRenderer() {
      this(false);
   }

   private HitEffectRenderer(boolean bodyTransforms) {
      this.bodyTransforms = bodyTransforms;
   }

   public void spawn(LivingEntity entity, Mode mode) {
      this.spawn(entity, mode, 0, 1.0F);
   }

   public void spawn(LivingEntity entity, Mode mode, int lifetime, float strength) {
      float initialPulse = 0.0F;
      if (this.bodyTransforms && mode == Mode.SQUISH) {
         float partial = Math.clamp(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true), 0.0F, 1.0F);
         Effect previous = this.find(entity.getId());
         if (previous != null && previous.mode == Mode.SQUISH) {
            initialPulse = bodyPulse(previous, partial);
            this.effects.remove(previous);
         }
      }
      if (this.effects.size() >= MAX_EFFECTS) this.effects.removeFirst();
      Effect next = new Effect(entity.getId(), entity.getBoundingBox().getCenter(), entity.getBbWidth(), entity.getBbHeight(),
         mode, false, lifetime, strength);
      next.initialPulse = initialPulse;
      this.effects.add(next);
   }

   public void spawn(Vec3 center, float width, Mode mode, boolean totem) {
      if (this.effects.size() >= MAX_EFFECTS) this.effects.removeFirst();
       this.effects.add(new Effect(-1, center, Math.max(0.35F, width), Math.max(1.0F, width * 2.0F), mode, totem, 0, 1.0F));
   }

   public void tick() {
      this.effects.removeIf(effect -> ++effect.age >= effect.lifetime);
   }

   public void clear() {
      this.effects.clear();
      if (this.bodyTransforms) PREPARED.clear();
   }

   public void render(float partial, float scale, float power) {
      if (this.effects.isEmpty()) return;
      Minecraft mc = Minecraft.getInstance();
      Vec3 camera = mc.gameRenderer.mainCamera().position();
      float size = Math.clamp(scale, 0.5F, 3.0F);
      float intensity = Math.clamp(power, 0.35F, 2.5F);
      ArrayList<Effect> lightning = new ArrayList<>();
      float[] markers = new float[MarkerRenderer.MAX_MARKERS * 4];
      float[] markerColors = new float[MarkerRenderer.MAX_MARKERS * 4];
      int markerCount = 0;
      RenderGlowingUtil.begin();

      for (Effect effect : this.effects) {
         Vec3 center = this.center(effect, mc);
         if (center == null || center.distanceToSqr(camera) > 2304.0) continue;
         float age = effect.age - 1.0F + partial;
         float progress = Mth.clamp(age / effect.lifetime, 0.0F, 1.0F);
         float pulse = Mth.sin(Mth.PI * Mth.clamp(age / effect.lifetime, 0.0F, 1.0F));
         float alpha = pulse * intensity;
         float radius = Math.max(0.55F, effect.width * 0.9F) * size;
         float phase = effect.phase + age * 0.14F;
         switch (effect.mode) {
            case SQUISH -> {
               // Squish is intentionally body-only. No extra rings, flashes or particles appear on hit.
               if (effect.totem) this.squishPulse(center, radius, phase, pulse, alpha, size);
            }
            case LIGHTNING -> {
               this.lightning3d(center, effect.height, radius, phase, alpha, size);
               if (lightning.size() < MAX_LIGHTNING) lightning.add(effect);
            }
            case DENT -> this.dent(center, effect.height, radius, phase, pulse, alpha, size);
            case RESONANCE -> {
               this.resonance(center, effect.height, radius, phase, pulse, alpha, size);
               if (markerCount < MarkerRenderer.MAX_MARKERS) {
                  Vec2 screen = OnRenderUtil.worldToScreen(center);
                  if (screen != null) {
                     int base = markerCount * 4;
                     markers[base] = screen.x;
                     markers[base + 1] = screen.y;
                     markers[base + 2] = radius * 24.0F * (0.55F + pulse * 0.45F);
                     markers[base + 3] = phase;
                     markerColors[base] = effect.totem ? 0.8F : 0.25F;
                     markerColors[base + 1] = effect.totem ? 1.0F : 0.75F;
                     markerColors[base + 2] = effect.totem ? 0.2F : 1.0F;
                     markerColors[base + 3] = alpha * 0.9F;
                     markerCount++;
                  }
               }
            }
         }
      }
      RenderGlowingUtil.flush(RenderGlowingUtil.BLOOM);
      if (!lightning.isEmpty()) this.renderLightningShader(lightning, partial, size, intensity, camera);
      if (markerCount > 0) MarkerRenderer.render(markerCount, markers, markerColors);
   }

   public static void prepare(LivingEntity entity, LivingEntityRenderState state) {
      PREPARED.remove(state);
      if (INSTANCE.bodyTransforms) {
         Effect effect = INSTANCE.find(entity.getId());
         if (effect != null && (effect.mode == Mode.SQUISH || effect.mode == Mode.DENT)) PREPARED.put(state, effect);
      }
   }

   public static void applyBodyTransform(LivingEntityRenderState state, PoseStack poseStack) {
      Effect effect = PREPARED.remove(state);
      if (effect == null) return;
      float partialTick = state.ageInTicks - (float)Math.floor(state.ageInTicks);
      float pulse = bodyPulse(effect, partialTick);
      if (effect.mode == Mode.SQUISH) {
         float press = Math.clamp(pulse * 0.28F, 0.0F, 0.65F);
         float spread = (float)(1.0 / Math.sqrt(1.0F - press));
         float expansion = 1.0F + Math.clamp(pulse * 0.24F, 0.0F, 0.9F);
         // Compress toward the feet; the extra hit expansion only widens the body.
         poseStack.scale(spread * expansion, 1.0F - press, spread * expansion);
      } else {
         float dent = pulse * 0.16F;
         poseStack.translate(0.0F, dent * 0.10F, dent * 0.08F);
         poseStack.scale(1.0F + dent * 0.16F, 1.0F + dent * 0.06F, 1.0F - dent);
         poseStack.mulPose(new Quaternionf().rotateY(dent * 0.16F));
      }
   }

   private Effect find(int entityId) {
      for (Effect effect : this.effects) if (effect.entityId == entityId) return effect;
      return null;
   }

   private static float smoothPulse(float progress) {
      float eased = progress * progress * (3.0F - 2.0F * progress);
      return Mth.sin(Mth.PI * eased);
   }

   private static float bodyPulse(Effect effect, float partial) {
      float progress = Math.clamp((effect.age - 1.0F + partial) / effect.lifetime, 0.0F, 1.0F);
      float fresh = smoothPulse(progress) * effect.strength;
      float carry = effect.initialPulse * (1.0F - progress) * (1.0F - progress);
      return Math.max(fresh, carry);
   }

   private Vec3 center(Effect effect, Minecraft mc) {
      if (effect.entityId >= 0 && mc.level != null) {
         net.minecraft.world.entity.Entity entity = mc.level.getEntity(effect.entityId);
         if (entity != null && !entity.isRemoved()) return entity.getBoundingBox().getCenter();
      }
      return effect.center;
   }

   private void squishPulse(Vec3 center, float radius, float phase, float pulse, float alpha, float size) {
      float compressed = 1.0F - pulse * 0.45F;
      for (int i = 0; i < 7; i++) {
         float y = (i - 3.0F) * radius * 0.20F * compressed;
         float half = radius * (0.42F + pulse * 0.25F) * (1.0F - Math.abs(i - 3) * 0.06F);
         planeBeam(center, -half, y, half, y, size * 0.014F, mix(0xFF47D9FF, 0xFFB35CFF, i / 6.0F), alpha * 0.75F);
      }
      RenderGlowingUtil.emit(center.x, center.y, center.z, radius * (0.24F + pulse * 0.18F), phase * 40.0F,
         RenderGlowingUtil.withAlpha(0xFFFFFFFF, alpha * 0.7F));
   }

   private void lightning3d(Vec3 center, float height, float radius, float phase, float alpha, float size) {
      for (int bolt = 0; bolt < 4; bolt++) {
         double angle = phase * 0.32 + bolt * Math.PI * 0.5;
         double previousX = center.x + Math.cos(angle) * radius * 0.18;
         double previousY = center.y + height * 0.92;
         double previousZ = center.z + Math.sin(angle) * radius * 0.18;
         for (int step = 1; step <= 9; step++) {
            float t = step / 9.0F;
            double x = center.x + Math.cos(angle + step * 1.7) * radius * (0.16 + t * 0.24);
            double y = center.y + height * (0.92 - t * 0.98);
            double z = center.z + Math.sin(angle + step * 1.3) * radius * (0.16 + t * 0.24);
            worldBeam(previousX, previousY, previousZ, x, y, z, size * 0.025F, 0xFF7ADFFF, alpha * (1.0F - t * 0.2F));
            previousX = x;
            previousY = y;
            previousZ = z;
         }
      }
      RenderGlowingUtil.emit(center.x, center.y, center.z, radius * 0.28F, phase * 22.0F,
         RenderGlowingUtil.withAlpha(0xFFFFFFFF, alpha));
   }

   private void dent(Vec3 center, float height, float radius, float phase, float pulse, float alpha, float size) {
      double frontX = center.x - RenderGlowingUtil.forwardX * radius * 0.45;
      double frontY = center.y - RenderGlowingUtil.forwardY * radius * 0.45;
      double frontZ = center.z - RenderGlowingUtil.forwardZ * radius * 0.45;
      for (int side = -1; side <= 1; side += 2) {
         double previousX = frontX + RenderGlowingUtil.rightX * side * radius * 0.68;
         double previousY = frontY - height * 0.42;
         double previousZ = frontZ + RenderGlowingUtil.rightZ * side * radius * 0.68;
         for (int i = 1; i <= 12; i++) {
            double t = i / 12.0;
            double pinch = Math.sin(t * Math.PI) * pulse * radius * 0.42;
            double x = frontX + RenderGlowingUtil.rightX * side * (radius * 0.68 - pinch);
            double y = frontY - height * 0.42 + t * height * 0.84;
            double z = frontZ + RenderGlowingUtil.rightZ * side * (radius * 0.68 - pinch);
            worldBeam(previousX, previousY, previousZ, x, y, z, size * 0.014F,
               mix(0xFFFF4B9B, 0xFF6B7CFF, (float)t), alpha * 0.72F);
            previousX = x;
            previousY = y;
            previousZ = z;
         }
      }
      worldBeam(frontX - RenderGlowingUtil.rightX * radius * 0.68, frontY, frontZ - RenderGlowingUtil.rightZ * radius * 0.68,
         center.x, center.y + (float)Math.sin(phase) * radius * 0.08, center.z, size * 0.018F, 0xFFFFFFFF, alpha);
   }

   private void resonance(Vec3 center, float height, float radius, float phase, float pulse, float alpha, float size) {
      for (int strand = 0; strand < 3; strand++) {
         double previousX = center.x, previousY = center.y - height * 0.55, previousZ = center.z;
         for (int i = 1; i <= 30; i++) {
            double t = i / 30.0;
            double angle = phase + strand * Math.PI * 2.0 / 3.0 + t * Math.PI * 3.0;
            double r = radius * (0.10 + t * 0.52) * (1.0F - pulse * 0.18F);
            double x = center.x + Math.cos(angle) * r;
            double y = center.y - height * 0.55 + t * height * 1.1;
            double z = center.z + Math.sin(angle) * r;
            worldBeam(previousX, previousY, previousZ, x, y, z, size * 0.012F,
               strand == 0 ? 0xFF42F5D0 : strand == 1 ? 0xFF7B62FF : 0xFFFFC34D, alpha * 0.8F);
            previousX = x;
            previousY = y;
            previousZ = z;
         }
      }
      RenderGlowingUtil.emit(center.x, center.y, center.z, radius * (0.16F + pulse * 0.20F), phase * 32.0F,
         RenderGlowingUtil.withAlpha(0xFFFFFFFF, alpha));
   }

   private void renderLightningShader(List<Effect> strikes, float partial, float size, float intensity, Vec3 camera) {
      if (this.lightningBroken || OnRenderUtil.modelViewMatrix == null || OnRenderUtil.projectionMatrix == null) return;
      RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      GpuTextureView depth = UiFramebuffer.view();
      if (main == null || depth == null || main.width <= 0 || main.height <= 0) return;
      try {
         this.ensureLightningTarget(main.width, main.height);
         CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
         encoder.copyTextureToTexture(main.getColorTexture(), this.lightningScene.getColorTexture(), 0, 0, 0, 0, 0, main.width, main.height);
         if (this.lightningData == null || this.lightningData.isClosed()) {
            this.lightningData = RenderSystem.getDevice().createBuffer(() -> "Templar hit lightning data", 136, LIGHTNING_UBO_SIZE);
         }
         MemoryStack stack = MemoryStack.stackPush();
         ByteBuffer data = stack.malloc(LIGHTNING_UBO_SIZE);
         this.putMatrix(data, new Matrix4f(OnRenderUtil.modelViewMatrix).mul(OnRenderUtil.projectionMatrix));
         this.putMatrix(data, new Matrix4f(OnRenderUtil.modelViewMatrix).mul(OnRenderUtil.projectionMatrix).invert());
         data.putFloat(main.width).putFloat(main.height).putFloat(System.nanoTime() / 1.0E9F).putFloat(strikes.size());
         data.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
         for (int i = 0; i < MAX_LIGHTNING; i++) {
            if (i < strikes.size()) {
               Effect effect = strikes.get(i);
               Vec3 center = this.center(effect, Minecraft.getInstance());
               float age = effect.age - 1.0F + partial;
               float flash = Mth.sin(Mth.PI * Mth.clamp(age / effect.lifetime, 0.0F, 1.0F)) * intensity;
               data.putFloat((float)(center.x - camera.x)).putFloat((float)(center.y - camera.y)).putFloat((float)(center.z - camera.z)).putFloat(flash);
            } else data.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
         }
         for (int i = 0; i < MAX_LIGHTNING; i++) {
            if (i < strikes.size()) {
               Effect effect = strikes.get(i);
               float age = effect.age - 1.0F + partial;
               data.putFloat(effect.phase).putFloat(0.22F * size).putFloat(effect.height + 1.0F).putFloat(Mth.clamp(age / 6.0F, 0.0F, 1.0F));
            } else data.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
         }
         for (int i = 0; i < MAX_LIGHTNING; i++) {
            if (i < strikes.size()) data.putFloat(0.18F).putFloat(0.78F).putFloat(1.0F).putFloat(1.0F);
            else data.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
         }
         data.flip();
         encoder.writeToBuffer(this.lightningData.slice(), data);
         stack.close();
         try (RenderPass pass = encoder.createRenderPass(() -> "templar/hit_lightning", main.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(LIGHTNING_PIPELINE);
            pass.setUniform("HitLightningData", this.lightningData);
            pass.bindTexture("Sampler0", this.lightningScene.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.bindTexture("Sampler1", depth, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.draw(6, 1, 0, 0);
         }
      } catch (Throwable throwable) {
         this.lightningBroken = true;
         throwable.printStackTrace();
      }
   }

   private void ensureLightningTarget(int width, int height) {
      if (this.lightningScene == null) this.lightningScene = new TextureTarget("Templar hit lightning scene", width, height, false, GpuFormat.RGBA8_UNORM);
      else if (this.lightningScene.width != width || this.lightningScene.height != height) this.lightningScene.resize(width, height);
   }

   private void putMatrix(ByteBuffer buffer, Matrix4f matrix) {
      float[] values = new float[16];
      matrix.get(values);
      for (float value : values) buffer.putFloat(value);
   }

   private static void planeBeam(Vec3 center, double x1, double y1, double x2, double y2, float width, int color, float alpha) {
      RenderGlowingUtil.glowBeamTapered(center.x + RenderGlowingUtil.rightX * x1 + RenderGlowingUtil.upX * y1,
         center.y + RenderGlowingUtil.rightY * x1 + RenderGlowingUtil.upY * y1, center.z + RenderGlowingUtil.rightZ * x1 + RenderGlowingUtil.upZ * y1,
         center.x + RenderGlowingUtil.rightX * x2 + RenderGlowingUtil.upX * y2,
         center.y + RenderGlowingUtil.rightY * x2 + RenderGlowingUtil.upY * y2, center.z + RenderGlowingUtil.rightZ * x2 + RenderGlowingUtil.upZ * y2,
         width, width * 0.22F, RenderGlowingUtil.withAlpha(color, alpha * 0.35F), RenderGlowingUtil.withAlpha(0xFFFFFFFF, alpha));
   }

   private static void worldBeam(double x1, double y1, double z1, double x2, double y2, double z2, float width, int color, float alpha) {
      RenderGlowingUtil.glowBeamTapered(x1, y1, z1, x2, y2, z2, width, width * 0.25F,
         RenderGlowingUtil.withAlpha(color, alpha * 0.35F), RenderGlowingUtil.withAlpha(0xFFFFFFFF, alpha));
   }

   private static int mix(int first, int second, float amount) {
      float t = Mth.clamp(amount, 0.0F, 1.0F);
      int r = (int)((first >> 16 & 255) * (1.0F - t) + (second >> 16 & 255) * t);
      int g = (int)((first >> 8 & 255) * (1.0F - t) + (second >> 8 & 255) * t);
      int b = (int)((first & 255) * (1.0F - t) + (second & 255) * t);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   private static final class Effect {
      private final int entityId;
      private final Vec3 center;
      private final float width;
      private final float height;
      private final Mode mode;
      private final boolean totem;
      private final float phase = (float)(Math.random() * Math.PI * 2.0);
      private final int lifetime;
      private final float strength;
      private int age;
      private float initialPulse;

      private Effect(int entityId, Vec3 center, float width, float height, Mode mode, boolean totem, int requestedLifetime, float strength) {
         this.entityId = entityId;
         this.center = center;
         this.width = width;
         this.height = height;
         this.mode = mode;
         this.totem = totem;
          int defaultLifetime = totem ? 42 : mode == Mode.SQUISH ? 16 : mode == Mode.RESONANCE ? 36 : mode == Mode.LIGHTNING ? 28 : 24;
          this.lifetime = requestedLifetime > 0 ? Math.clamp(requestedLifetime, 2, 100) : defaultLifetime;
          this.strength = Float.isFinite(strength) ? Math.clamp(strength, 0.1F, 3.0F) : 1.0F;
      }
   }
}
