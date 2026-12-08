package tech.templar.features.module.visuals;

import java.util.ArrayList;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import tech.templar.base.event.Attack;
import tech.templar.base.event.Event;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.WorldRenderEvent;
import tech.templar.base.module.Category;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.setting.Size;
import tech.templar.render.HitEffectRenderer;

@ModuleInfo(name = "Hit Effect", desc = "Сжатие и расширение цели при попадании", category = Category.Visuals)
public final class HitEffect extends Module {
   public final Size speed = new Size("Скорость жмяка").mmi(0.1F, 5.0F, 0.1F).defaultValue(1.0F);
   public final Size strength = new Size("Сила жмяка").mmi(0.1F, 3.0F, 0.05F).defaultValue(1.0F);
   private final ArrayList<Attack> pending = new ArrayList<>();
   private final HitEffectRenderer renderer = HitEffectRenderer.INSTANCE;
   private ClientLevel level;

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
      this.pending.clear();
      this.renderer.clear();
      this.level = null;
   }

   @Override
   public void onEvent(Event event) {
      if (!(event instanceof Attack) && !(event instanceof TickEvent) && !(event instanceof WorldRenderEvent)) {
         return;
      }

      if (this.level != mc.level) {
         this.clear();
         this.level = mc.level;
      }

      if (this.level == null || mc.player == null) {
         return;
      }

      if (event instanceof Attack attack) {
         if (attack.getEntity() instanceof LivingEntity target && target != mc.player && this.pending.size() < 64) {
            this.pending.add(attack);
         }
      } else if (event instanceof TickEvent) {
         if (!mc.isPaused()) {
            this.renderer.tick();
            for (Attack attack : this.pending) {
                if (attack.getEntity() instanceof LivingEntity target
                   && !attack.isCancelled() && target.level() == this.level && !target.isRemoved()) {
                    int durationTicks = Math.clamp(Math.round(16.0F / Math.clamp(this.speed.getValue(), 0.1F, 5.0F)), 4, 80);
                    this.renderer.spawn(target, HitEffectRenderer.Mode.SQUISH, durationTicks, this.strength.getValue());
                }
            }
            this.pending.clear();
         }
      } else {
          float partial = Math.clamp(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true), 0.0F, 1.0F);
           this.renderer.render(partial, 1.0F, this.strength.getValue());
      }
   }
}
