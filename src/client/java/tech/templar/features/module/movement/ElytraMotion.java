package tech.templar.features.module.movement;

import lombok.Generated;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import tech.templar.Templar;
import tech.templar.features.module.combat.Aura;
import tech.templar.base.module.Category;
import tech.templar.base.event.Event;
import tech.templar.util.math.GetNearestPointUtil;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.base.event.Travel;

@ModuleInfo(name = "ElytraMotion", category = Category.Movement)
public class ElytraMotion extends Module {
   public boolean active;

   @Override
   public void onDisable() {
      super.onDisable();
      this.active = false;
   }

   @Override
   public void onEvent(Event event) {
      if (event instanceof Travel e && e.getEntity() == mc.player) {
         Aura aura = Templar.getInstance().getModuleManager().find(Aura.class);
         LivingEntity target = aura != null && aura.isEnabled() ? aura.target : null;
         if (target != null && !target.isFallFlying()) {
            if (mc.player.getEyePosition().distanceTo(GetNearestPointUtil.getNearestPoint(target.getBoundingBox(), 0.0)) < 2.5) {
               e.setOldVelocity(Vec3.ZERO);
               this.active = true;
            } else {
               this.active = false;
            }
         } else {
            this.active = false;
         }
      }
   }

   @Generated
   public boolean isActive() {
      return this.active;
   }
}
