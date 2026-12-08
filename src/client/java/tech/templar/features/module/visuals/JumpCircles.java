package tech.templar.features.module.visuals;

import java.util.ArrayList;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import tech.templar.base.event.Event;
import tech.templar.base.event.JumpEvent;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.WorldRenderEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.Size;
import tech.templar.render.RenderGlowingUtil;
import tech.templar.ui.ThemeManager;

@ModuleInfo(name = "Jump Circles", desc = "Плавные светящиеся круги на месте прыжка", category = Category.Visuals)
public final class JumpCircles extends Module {
   private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("templar", "textures/jumpcircle/circle.png");
   public final Size radius = new Size("Радиус").mmi(0.4F, 2.5F, 0.05F).defaultValue(1.15F);
   public final Size lifetime = new Size("Время жизни").mmi(0.5F, 3.0F, 0.1F).defaultValue(1.3F);
   private final ArrayList<Ring> rings = new ArrayList<>();
   private ClientLevel level;

   public JumpCircles() {
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(this::clear));
   }

   private void clear() { this.rings.clear(); this.level = null; }

   @Override
   public void onDisable() { this.clear(); super.onDisable(); }

   @Override
   public void onEvent(Event event) {
      if (this.level != mc.level) { this.clear(); this.level = mc.level; }
      if (mc.player == null || this.level == null) return;
      if (event instanceof JumpEvent && !mc.player.isSpectator()) {
         if (this.rings.size() == 32) this.rings.removeFirst();
         this.rings.add(new Ring(mc.player.position().add(0, 0.025, 0), Math.round(this.lifetime.getValue() * 20)));
      } else if (event instanceof TickEvent && !mc.isPaused()) {
         this.rings.removeIf(ring -> ++ring.age >= ring.duration);
      } else if (event instanceof WorldRenderEvent && !this.rings.isEmpty()) {
         float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         RenderGlowingUtil.begin();
         for (Ring ring : this.rings) {
            float t = Math.clamp((ring.age + partial) / ring.duration, 0.0F, 1.0F);
            float expansion = 1.0F - (float)Math.pow(1.0F - t, 3);
            float alpha = Math.min(1.0F, t * 10.0F) * (1.0F - t) * (1.0F - t);
            float size = this.radius.getValue() * (0.18F + 0.82F * expansion);
            RenderGlowingUtil.flatQuad(ring.center.x, ring.center.y, ring.center.z, size, t * 0.55F,
               RenderGlowingUtil.withAlpha(ThemeManager.primary(), alpha * 0.80F),
               RenderGlowingUtil.withAlpha(ThemeManager.secondary(), alpha * 0.80F));
         }
         RenderGlowingUtil.flush(TEXTURE);
      }
   }

   private static final class Ring {
      final Vec3 center;
      final int duration;
      int age;
      Ring(Vec3 center, int duration) { this.center = center; this.duration = Math.max(2, duration); }
   }
}
