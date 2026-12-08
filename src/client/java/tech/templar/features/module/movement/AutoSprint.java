package tech.templar.features.module.movement;

import lombok.Generated;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import tech.templar.base.event.Attack;
import tech.templar.base.module.Category;
import tech.templar.base.event.Event;
import tech.templar.base.setting.Glow;
import tech.templar.base.module.Module;
import tech.templar.base.module.ModuleInfo;
import tech.templar.network.SendPacketUtil;
import tech.templar.base.event.SetConditionEvent;
import tech.templar.util.net.Sprint;

@ModuleInfo(name = "AutoSprint", category = Category.Movement, desc = "Автоматически спринтит")
public class AutoSprint extends Module {
   public final Glow keepSprint = new Glow("KeepSprint");

   @Override
   public void onEvent(Event event) {
      if (event instanceof Attack e && this.keepSprint.getValue() && !e.isCancelled()) {
         int slot = mc.player.getInventory().getSelectedSlot();
         SendPacketUtil.sendSilentPacket(new ServerboundSetCarriedItemPacket(slot % 8 + 1));
         SendPacketUtil.sendSilentPacket(new ServerboundSetCarriedItemPacket(slot));
      }

      if (event instanceof SetConditionEvent e) {
         e.setCondition(
            !mc.player.isSprinting()
               && !mc.player.isFallFlying()
               && mc.player.input.hasForwardImpulse()
               && mc.player.isSprintingPossible(mc.player.getAbilities().flying)
               && !mc.player.isSlowDueToUsingItem()
               && (!mc.player.isMovingSlowly() || mc.player.isUnderWater())
               && (!mc.player.horizontalCollision || mc.player.minorHorizontalCollision)
         );
      }

      if (event instanceof Sprint e && mc.player.isFallFlying()) {
         e.setSprinting(false);
      }
   }

   @Generated
   public Glow getKeepSprint() {
      return this.keepSprint;
   }
}
