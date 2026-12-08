package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import tech.templar.ui.HudManager;
import tech.templar.util.ui.Push;

@Mixin(BossHealthOverlay.class)
public class BossHealthOverlayMixin {
   @Shadow
   @Final
   private Map<UUID, LerpingBossEvent> events;
   @Unique
   private final Push templar$bossShift = new Push();

   @WrapMethod(method = "extractRenderState")
   private void templar$avoidHud(GuiGraphicsExtractor graphics, Operation<Void> original) {
      long now = System.nanoTime();
      float target = HudManager.bossBarShift(graphics.guiWidth(), graphics.guiHeight(), this.events.values());
      if (this.events.isEmpty()) {
         this.templar$bossShift.snap(0.0F);
      } else {
         this.templar$bossShift.moveTo(target, now, 180000000L);
      }

      float shift = this.templar$bossShift.value(now);
      if (shift < 0.01F) {
         original.call(new Object[]{graphics});
      } else {
         graphics.pose().pushMatrix();
         graphics.pose().translate(0.0F, shift);

         try {
            original.call(new Object[]{graphics});
         } finally {
            graphics.pose().popMatrix();
         }
      }
   }
}
