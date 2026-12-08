package tech.templar.features.module.visuals;

import java.util.ArrayList;
import java.util.Random;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import tech.templar.base.event.Attack;
import tech.templar.base.event.Event;
import tech.templar.base.event.Packet;
import tech.templar.base.event.PacketDirection;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.WorldRenderEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.ColorMode;
import tech.templar.base.setting.Glow;
import tech.templar.base.setting.Size;
import tech.templar.base.setting.Targets;
import tech.templar.render.RenderGlowingUtil;
import tech.templar.ui.ThemeManager;

@ModuleInfo(name = "Particles", desc = "Частицы при ударе, по миру и при срабатывании тотема", category = Category.Visuals)
public class Particles extends Module {
   private static final String HIT = "Удар";
   private static final String WORLD = "По миру";
   private static final String TOTEM = "Тотем";
   private static final int MAX_PARTICLES = 1024;
   private static final String[] STYLE_NAMES = {"Bloom", "Boom", "Cross", "Dollar", "Crown", "Snow", "Star", "Sparkle"};
   private static final Identifier[] TEXTURES = {
      texture("bloom"), texture("boom"), texture("cross"), texture("dollar"),
      texture("crown"), texture("snow"), texture("star"), texture("sparkle")
   };

   public final Targets sources = new Targets("Появление").values(
      new Glow(HIT).defaultValue(true),
      new Glow(WORLD).defaultValue(true),
      new Glow(TOTEM).defaultValue(true)
   );
   public final ColorMode style = new ColorMode("Текстура") {
      @Override
      public void setValue(String value) {
         for (String style : STYLE_NAMES) {
            if (style.equalsIgnoreCase(value)) {
               super.setValue(style);
               return;
            }
         }
         // Old configs may still contain the removed "Случайно" value.
         super.setValue("Star");
      }
   }.values(STYLE_NAMES).defaultValue("Star");
   public final Size count = new Size("Количество при ударе").mmi(4, 48, 1).defaultValue(16).setVisible(() -> this.sources.isEnabled(HIT));
   public final Size worldCount = new Size("Количество по миру").mmi(20, 200, 1).defaultValue(80).setVisible(() -> this.sources.isEnabled(WORLD));
   public final Size size = new Size("Размер").mmi(0.05F, 0.4F, 0.01F).defaultValue(0.16F);
   public final Size lifetime = new Size("Время жизни").mmi(0.5F, 5.0F, 0.1F).defaultValue(2.0F);
   public final Size speed = new Size("Скорость").mmi(0.2F, 2.0F, 0.1F).defaultValue(1.0F);

   private final Random random = new Random();
   private final ArrayList<Sprite> particles = new ArrayList<>();
   private final ArrayList<Attack> attacks = new ArrayList<>();
   private ClientLevel level;
   private volatile long generation;

   public Particles() {
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(this::clear));
   }

   private static Identifier texture(String name) {
      return Identifier.fromNamespaceAndPath("templar", "textures/particles/" + name + ".png");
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
      this.generation++;
      this.particles.clear();
      this.attacks.clear();
      this.level = null;
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof Packet packet) {
         if (packet.getType() == PacketDirection.RECEIVE && !packet.isCancelled()
            && packet.getPacket() instanceof ClientboundEntityEventPacket status && status.getEventId() == 35) {
            ClientLevel receivedLevel = mc.level;
            long receivedGeneration = this.generation;
            // Receive events run on Netty; resolve entities and create particles on the client thread.
            mc.execute(() -> {
               if (this.isEnabled() && this.generation == receivedGeneration && receivedLevel != null
                  && mc.level == receivedLevel && mc.player != null && this.sources.isEnabled(TOTEM)) {
                  this.checkLevel();
                  Entity entity = status.getEntity(receivedLevel);
                  if (entity instanceof LivingEntity && entity.distanceToSqr(mc.player) <= 2304.0) {
                     this.burst(entity, true);
                  }
               }
            });
         }
         return;
      }
      if (!(event instanceof TickEvent) && !(event instanceof WorldRenderEvent) && !(event instanceof Attack)) {
         return;
      }
      this.checkLevel();
       if (this.level == null || mc.player == null) {
          return;
       }
       if (event instanceof Attack attack) {
         if (this.sources.isEnabled(HIT) && attack.getEntity() instanceof LivingEntity && this.attacks.size() < 64) {
            // Defer until all listeners have had a chance to cancel the attack.
            this.attacks.add(attack);
         }
      } else if (event instanceof TickEvent) {
         if (!mc.isPaused()) {
            this.tick();
         }
      } else {
         this.render();
      }
   }

   private void checkLevel() {
      if (this.level != mc.level || mc.player == null) {
         this.clear();
         this.level = mc.level;
      }
   }

   private void tick() {
       boolean removeTotemPop = Removals.active(Removals.TOTEM_POP);
       for (int i = this.particles.size() - 1; i >= 0; i--) {
          Sprite particle = this.particles.get(i);
          if (!this.sources.isEnabled(particle.source) || removeTotemPop && particle.source.equals(TOTEM)
             || particle.age >= particle.maxAge
             || particle.position.distanceToSqr(mc.player.position()) > 2304.0) {
            this.particles.remove(i);
            continue;
         }
         particle.previousPosition = particle.position;
         particle.previousSpin = particle.spin;
         particle.age++;
         if (particle.source.equals(WORLD)) {
            double phase = particle.age * 0.08 + particle.phase;
            particle.position = particle.position.add(
               particle.velocity.x + Math.sin(phase) * 0.006,
               particle.velocity.y,
               particle.velocity.z + Math.cos(phase) * 0.006
            );
         } else {
            Vec3 next = particle.position.add(particle.velocity);
            if (this.level.noCollision(mc.player, new AABB(next, next).inflate(0.025))) {
               particle.position = next;
            } else {
               particle.velocity = new Vec3(particle.velocity.x * 0.45, Math.abs(particle.velocity.y) * 0.35, particle.velocity.z * 0.45);
            }
          particle.velocity = particle.velocity.scale(0.96).add(0.0, -0.004, 0.0);
         }
         particle.spin += particle.spinSpeed;
      }
      for (Attack attack : this.attacks) {
         Entity target = attack.getEntity();
         if (!attack.isCancelled() && this.sources.isEnabled(HIT) && target.level() == this.level && !target.isRemoved()) {
            this.burst(target, false);
         }
      }
      this.attacks.clear();
      if (this.sources.isEnabled(WORLD)) {
         this.spawnWorld();
      }
   }

   private void burst(Entity entity, boolean totem) {
       if (totem && Removals.active(Removals.TOTEM_POP)) {
          return;
       }
       String source = totem ? TOTEM : HIT;
      int amount = totem ? 64 : Math.clamp(this.count.getValue().intValue(), 4, 48);
      Vec3 center = entity.getBoundingBox().getCenter();
      if (!totem && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == entity) {
         center = hit.getLocation();
      }
      double velocity = Math.clamp(this.speed.getValue(), 0.2F, 2.0F);
      for (int i = 0; i < amount; i++) {
         double angle = this.random.nextDouble() * Math.PI * 2.0;
         double radius = (0.035 + this.random.nextDouble() * (totem ? 0.16 : 0.12)) * velocity;
         Vec3 position = center.add(
            (this.random.nextDouble() - 0.5) * entity.getBbWidth(),
            (this.random.nextDouble() - 0.5) * entity.getBbHeight() * (totem ? 0.8 : 0.25),
            (this.random.nextDouble() - 0.5) * entity.getBbWidth()
         );
         Vec3 motion = new Vec3(Math.cos(angle) * radius,
            (totem ? 0.08 + this.random.nextDouble() * 0.18 : (this.random.nextDouble() - 0.25) * 0.18) * velocity,
            Math.sin(angle) * radius);
         int color = totem ? (this.random.nextBoolean() ? 0xFF79E34D : 0xFFFFD84A) : this.themeColor();
         this.add(source, position, motion, color);
      }
   }

   private void spawnWorld() {
      int active = 0;
      for (Sprite particle : this.particles) {
         if (particle.source.equals(WORLD)) {
            active++;
         }
      }
      int desired = Math.clamp(this.worldCount.getValue().intValue(), 20, 200);
      if (active > desired) {
         int excess = active - desired;
         for (int i = this.particles.size() - 1; i >= 0 && excess > 0; i--) {
            if (this.particles.get(i).source.equals(WORLD)) {
               this.particles.remove(i);
               excess--;
            }
         }
      }
      Vec3 origin = mc.gameRenderer.mainCamera().position();
      double velocity = Math.clamp(this.speed.getValue(), 0.2F, 2.0F);
      for (int i = 0; i < Math.min(8, desired - active); i++) {
         double angle = this.random.nextDouble() * Math.PI * 2.0;
         double radius = 3.0 + this.random.nextDouble() * 13.0;
         Vec3 position = origin.add(Math.cos(angle) * radius, this.random.nextDouble() * 9.0 - 3.0, Math.sin(angle) * radius);
         BlockPos block = BlockPos.containing(position);
         if (this.level.isOutsideBuildHeight(block) || !this.level.hasChunkAt(block)
            || !this.level.getFluidState(block).isEmpty() || !this.level.noCollision(mc.player, new AABB(position, position).inflate(0.1))) {
            continue;
         }
         Vec3 motion = new Vec3((this.random.nextDouble() - 0.5) * 0.025, 0.008 + this.random.nextDouble() * 0.018,
            (this.random.nextDouble() - 0.5) * 0.025).scale(velocity);
         this.add(WORLD, position, motion, this.themeColor());
      }
   }

   private int themeColor() {
      return ThemeManager.mix(ThemeManager.primary(), 0xFFFFFFFF, this.random.nextFloat() * 0.35F);
   }

   private void add(String source, Vec3 position, Vec3 velocity, int color) {
      if (this.particles.size() >= MAX_PARTICLES) {
          if (source.equals(WORLD)) {
            return;
         }
         int oldest = 0;
         for (int i = 0; i < this.particles.size(); i++) {
            String existing = this.particles.get(i).source;
             if (existing.equals(WORLD)) {
               oldest = i;
               break;
            }
         }
         this.particles.remove(oldest);
      }
      int texture = 0;
       for (int i = 0; i < STYLE_NAMES.length; i++) {
          if (this.style.is(STYLE_NAMES[i])) {
             texture = i;
             break;
          }
       }
      int ticks = Math.max(2, Math.round(Math.clamp(this.lifetime.getValue(), 0.5F, 5.0F) * 20.0F * (0.8F + this.random.nextFloat() * 0.4F)));
      this.particles.add(new Sprite(source, position, velocity, color, texture, ticks,
         this.random.nextFloat() * 360.0F, (this.random.nextFloat() - 0.5F) * 8.0F));
   }

   private void render() {
      if (this.particles.isEmpty()) {
         return;
      }
      float partial = Math.clamp(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true), 0.0F, 1.0F);
      float half = Math.clamp(this.size.getValue(), 0.05F, 0.4F) * 0.8F;
      Vec3 camera = mc.gameRenderer.mainCamera().position();
      RenderGlowingUtil.begin();
      for (int texture = 0; texture < TEXTURES.length; texture++) {
         for (Sprite particle : this.particles) {
            if (particle.texture != texture || !this.sources.isEnabled(particle.source)) {
               continue;
            }
            Vec3 position = particle.previousPosition.lerp(particle.position, partial);
            double distance = position.distanceToSqr(camera);
            if (distance > 2304.0 || distance < 0.04) {
               continue;
            }
            float age = Math.max(0.0F, particle.age - 1.0F + partial);
            float progress = Math.clamp(age / particle.maxAge, 0.0F, 1.0F);
            float alpha = Math.min(1.0F, age / 3.0F) * Math.min(1.0F, (1.0F - progress) / 0.35F);
            float spin = particle.previousSpin + (particle.spin - particle.previousSpin) * partial;
            RenderGlowingUtil.glowSprite(position.x, position.y, position.z, half, spin,
               RenderGlowingUtil.withAlpha(particle.color, alpha * 0.9F));
         }
         RenderGlowingUtil.flush(TEXTURES[texture]);
      }
   }

   private static final class Sprite {
      private final String source;
      private final int color;
      private final int texture;
      private final int maxAge;
      private final float spinSpeed;
      private final float phase;
      private Vec3 position;
      private Vec3 previousPosition;
      private Vec3 velocity;
      private float spin;
      private float previousSpin;
      private int age;

      private Sprite(String source, Vec3 position, Vec3 velocity, int color, int texture, int maxAge, float spin, float spinSpeed) {
         this.source = source;
         this.position = position;
         this.previousPosition = position;
         this.velocity = velocity;
         this.color = color;
         this.texture = texture;
         this.maxAge = maxAge;
         this.spin = spin;
         this.previousSpin = spin;
         this.spinSpeed = spinSpeed;
         this.phase = spin * 0.017453292F;
      }
   }
}
