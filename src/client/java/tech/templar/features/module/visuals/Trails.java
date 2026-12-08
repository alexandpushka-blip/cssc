package tech.templar.features.module.visuals;

import java.util.ArrayList;
import java.util.Random;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import tech.templar.base.event.Event;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.WorldRenderEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Size;
import tech.templar.render.RenderGlowingUtil;
import tech.templar.render.OnRenderUtil;
import tech.templar.render.TrailsRenderer;
import tech.templar.render.TrailsRenderer.Mode;
import tech.templar.render.particle.MovementTrail;
import tech.templar.ui.ThemeManager;

@ModuleInfo(name = "Trails", desc = "Анимированные следы за игроком в цвете темы", category = Category.Visuals)
public final class Trails extends Module {
   private static final int MAX_PARTICLES = 1280;
    private static final String[] TEXTURE_NAMES = {"Bloom", "Boom", "Cross", "Dollar", "Crown", "Snow", "Star", "Sparkle"};
   private static final Identifier[] TEXTURES = {
      texture("bloom"), texture("boom"), texture("cross"), texture("dollar"),
      texture("crown"), texture("snow"), texture("star"), texture("sparkle")
   };

   public final ColorMode mode = new ColorMode("Режим") {
      @Override
      public void setValue(String value) {
         super.setValue(Mode.from(value).label);
      }
   }.values(Mode.names()).defaultValue(Mode.HELIX.label);
   public final Size length = new Size("Длина").mmi(2, 40, 0.5F).defaultValue(16);
   public final Size lifetime = new Size("Время жизни").mmi(0.5F, 5.0F, 0.1F).defaultValue(2.0F);
   public final Size width = new Size("Ширина").mmi(0.15F, 1.5F, 0.05F).defaultValue(0.65F).setVisible(() -> !this.isParticles());
   public final Size brightness = new Size("Яркость").mmi(0.2F, 1.5F, 0.05F).defaultValue(0.9F);
   public final Size density = new Size("Плотность").mmi(0.5F, 2.0F, 0.1F).defaultValue(1.0F);
   public final Size animationSpeed = new Size("Скорость анимации").mmi(0.2F, 3.0F, 0.1F).defaultValue(1.0F).setVisible(() -> !this.isParticles());
   public final Glow firstPerson = new Glow("От первого лица").defaultValue(true);
    public final ColorMode texture = new ColorMode("Текстура") {
       @Override
       public void setValue(String value) {
          for (String texture : TEXTURE_NAMES) {
             if (texture.equalsIgnoreCase(value)) {
                super.setValue(texture);
                return;
             }
          }
          // Migrate old configurations that selected the retired random option.
          super.setValue("Star");
       }
    }.values(TEXTURE_NAMES)
       .defaultValue("Star").setVisible(this::isParticles);
   public final Size size = new Size("Размер").mmi(0.05F, 0.4F, 0.01F).defaultValue(0.16F).setVisible(this::isParticles);
   public final Size speed = new Size("Скорость").mmi(0.2F, 2.0F, 0.1F).defaultValue(1.0F).setVisible(this::isParticles);

   private final MovementTrail path = new MovementTrail();
   private final TrailsRenderer renderer = new TrailsRenderer();
   private final ArrayList<Sprite> particles = new ArrayList<>();
   private final Random random = new Random();
   private ClientLevel level;
   private LocalPlayer player;
   private Vec3 lastParticlePosition;
   private Mode activeMode;
   private long ticks;

   public Trails() {
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(this::clear));
   }

   private static Identifier texture(String name) {
      return Identifier.fromNamespaceAndPath("templar", "textures/particles/" + name + ".png");
   }

   private boolean isParticles() {
      return this.mode.is(Mode.PARTICLES.label);
   }

   @Override
   public void onEnable() {
      this.clear();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      this.clear();
      super.onDisable();
   }

   private void clear() {
      this.path.clear();
      this.particles.clear();
      this.lastParticlePosition = null;
      this.level = null;
      this.player = null;
      this.activeMode = null;
      this.ticks = 0;
   }

   @Override
   public void onEvent(Event event) {
      if (!(event instanceof TickEvent) && !(event instanceof WorldRenderEvent)) {
         return;
      }
      Mode selected = Mode.from(this.mode.getValue());
      if (this.level != mc.level || this.player != mc.player || this.activeMode != selected) {
         this.clear();
         this.level = mc.level;
         this.player = mc.player;
         this.activeMode = selected;
      }
      if (this.level == null || this.player == null) {
         return;
      }
      if (this.player.isSpectator() || !this.player.isAlive()) {
         this.path.clear();
         this.particles.clear();
         this.lastParticlePosition = null;
         return;
      }
      if (event instanceof TickEvent) {
         if (!mc.isPaused()) {
            this.tick();
         }
       } else if (this.firstPerson.getValue() || !mc.options.getCameraType().isFirstPerson()) {
          float partial = Math.clamp(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true), 0.0F, 1.0F);
          if (this.activeMode == Mode.PARTICLES) {
             this.renderParticles(partial);
          } else {
             float lifetime = Math.clamp(this.lifetime.getValue(), 0.5F, 5.0F) * 20.0F;
             double renderTime = this.ticks - 1.0 + partial;
              this.renderer.render(this.path.renderPoints(OnRenderUtil.getInterpolatedPos(this.player, partial),
                    this.player.getBbHeight(), renderTime, lifetime, this.length.getValue()), this.activeMode, renderTime, lifetime,
                 Math.clamp(this.width.getValue(), 0.15F, 1.5F), Math.clamp(this.brightness.getValue(), 0.2F, 1.5F),
                Math.clamp(this.animationSpeed.getValue(), 0.2F, 3.0F), Math.clamp(this.density.getValue(), 0.5F, 2.0F));
         }
      }
   }

   private void tick() {
      this.ticks++;
      Vec3 position = this.player.position();
      if (this.path.sample(position, this.player.getBbHeight(), this.ticks, this.lifetime.getValue(),
         this.length.getValue(), this.density.getValue())) {
         this.particles.clear();
         this.lastParticlePosition = null;
      }
      if (this.activeMode != Mode.PARTICLES) {
         return;
      }
      double maxDistance = Math.clamp(this.length.getValue(), 2.0F, 40.0F);
      for (int i = this.particles.size() - 1; i >= 0; i--) {
         Sprite particle = this.particles.get(i);
         if (++particle.age >= particle.maxAge || particle.position.distanceToSqr(position) > maxDistance * maxDistance) {
            this.particles.remove(i);
            continue;
         }
         particle.previousPosition = particle.position;
         particle.previousSpin = particle.spin;
         Vec3 next = particle.position.add(particle.velocity);
         if (this.level.noCollision(this.player, new AABB(next, next).inflate(0.025))) {
            particle.position = next;
         } else {
            particle.velocity = new Vec3(particle.velocity.x * 0.45, Math.abs(particle.velocity.y) * 0.35, particle.velocity.z * 0.45);
         }
         particle.velocity = particle.velocity.scale(0.96).add(0.0, 0.0005, 0.0);
         particle.spin += particle.spinSpeed;
      }
      this.spawnParticles(position);
   }

   private void spawnParticles(Vec3 position) {
      if (this.lastParticlePosition != null) {
         double distance = this.lastParticlePosition.distanceTo(position);
         if (distance > 0.025 && distance < MovementTrail.TELEPORT_DISTANCE) {
            int steps = Math.clamp((int)Math.ceil(distance / (0.12 / Math.clamp(this.density.getValue(), 0.5F, 2.0F))), 1, 48);
            float height = this.player.getBbHeight();
            int layers = Math.clamp((int)Math.ceil(height / 0.45), 2, 6);
            for (int i = 0; i < steps; i++) {
               Vec3 point = this.lastParticlePosition.lerp(position, (i + 1.0) / steps);
               for (int j = 0; j < layers && this.particles.size() < MAX_PARTICLES; j++) {
                  Vec3 offset = point.add((this.random.nextDouble() - 0.5) * 0.35,
                     (j + this.random.nextDouble()) / layers * height, (this.random.nextDouble() - 0.5) * 0.35);
                  float lightness = this.random.nextFloat() * 0.25F;
                   int textureIndex = this.textureIndex();
                  int duration = Math.max(2, Math.round(Math.clamp(this.lifetime.getValue(), 0.5F, 5.0F)
                     * 20.0F * (0.8F + this.random.nextFloat() * 0.4F)));
                  this.particles.add(new Sprite(offset, new Vec3(0.0, 0.003 * Math.clamp(this.speed.getValue(), 0.2F, 2.0F), 0.0),
                     lightness, textureIndex, duration, this.random.nextFloat() * 360.0F, (this.random.nextFloat() - 0.5F) * 8.0F));
               }
            }
         }
      }
      this.lastParticlePosition = position;
   }

   private int textureIndex() {
      for (int i = 0; i < TEXTURE_NAMES.length; i++) {
         if (this.texture.is(TEXTURE_NAMES[i])) {
            return i;
         }
      }
      return 0;
   }

   private void renderParticles(float partial) {
      if (this.particles.isEmpty()) {
         return;
      }
      float half = Math.clamp(this.size.getValue(), 0.05F, 0.4F) * 0.8F;
      Vec3 camera = mc.gameRenderer.mainCamera().position();
      RenderGlowingUtil.begin();
      for (int textureIndex = 0; textureIndex < TEXTURES.length; textureIndex++) {
         for (Sprite particle : this.particles) {
            if (particle.texture != textureIndex) {
               continue;
            }
            Vec3 position = particle.previousPosition.lerp(particle.position, partial);
            double distance = position.distanceToSqr(camera);
            if (distance > 2304.0 || distance < 0.16) {
               continue;
            }
            float age = Math.max(0.0F, particle.age - 1.0F + partial);
            float progress = Math.clamp(age / particle.maxAge, 0.0F, 1.0F);
            float alpha = Math.min(1.0F, age / 3.0F) * Math.min(1.0F, (1.0F - progress) / 0.35F)
               * Math.clamp(this.brightness.getValue(), 0.2F, 1.5F) * (float)Math.min(1.0, (Math.sqrt(distance) - 0.4) / 0.6);
            RenderGlowingUtil.glowSprite(position.x, position.y, position.z, half,
               particle.previousSpin + (particle.spin - particle.previousSpin) * partial,
               RenderGlowingUtil.withAlpha(ThemeManager.mix(ThemeManager.primary(), 0xFFFFFFFF, particle.lightness), alpha * 0.9F));
         }
         RenderGlowingUtil.flush(TEXTURES[textureIndex]);
      }
   }

   private static final class Sprite {
      final float lightness;
      final int texture;
      final int maxAge;
      final float spinSpeed;
      Vec3 position;
      Vec3 previousPosition;
      Vec3 velocity;
      float spin;
      float previousSpin;
      int age;

      Sprite(Vec3 position, Vec3 velocity, float lightness, int texture, int maxAge, float spin, float spinSpeed) {
         this.position = this.previousPosition = position;
         this.velocity = velocity;
         this.lightness = lightness;
         this.texture = texture;
         this.maxAge = maxAge;
         this.spin = this.previousSpin = spin;
         this.spinSpeed = spinSpeed;
      }
   }
}
