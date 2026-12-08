package tech.templar.base.mixins;

import it.unimi.dsi.fastutil.floats.FloatUnaryOperator;
import net.minecraft.client.DeltaTracker.Timer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import tech.templar.util.system.SetTimerUtil;

@Mixin(Timer.class)
public class DeltaTrackerTimerMixin {
   @Redirect(method = "advanceGameTime", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/floats/FloatUnaryOperator;apply(F)F"))
   private float timerModify(FloatUnaryOperator operator, float tickTime) {
      float msPerTick = operator.apply(tickTime);
      return SetTimerUtil.getTimer() != 1.0F ? msPerTick / SetTimerUtil.getTimer() : msPerTick;
   }
}
