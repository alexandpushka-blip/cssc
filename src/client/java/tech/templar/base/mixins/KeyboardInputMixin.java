package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.Templar;
import tech.templar.base.event.Move;
import tech.templar.features.module.combat.TriggerBot;
import tech.templar.features.module.combat.KillAura;
import tech.templar.features.module.movement.AutoSprint;
import tech.templar.util.player.AuraFreeCorrection;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {
   @Unique
   private static float calculateImpulse(boolean positive, boolean negative) {
      if (positive == negative) {
         return 0.0F;
      } else {
         return positive ? 1.0F : -1.0F;
      }
   }

   /** Состояние клавиш за тик: отдаётся модулям до расчёта вектора хода. */
   @ModifyExpressionValue(
      method = "tick",
      at = @At(value = "NEW", target = "(ZZZZZZZ)Lnet/minecraft/world/entity/player/Input;")
   )
   private Input templar$onKeyPresses(Input keyPresses) {
      float forward = calculateImpulse(keyPresses.forward(), keyPresses.backward());
      float strafe = calculateImpulse(keyPresses.left(), keyPresses.right());
      Move event = new Move(
         forward,
         strafe,
         keyPresses.jump(),
         keyPresses.shift(),
         autoSprintSprint(forward, keyPresses.sprint()),
         true
      );
       event.post();
       TriggerBot.filterMovement(event);
        return new Input(
         event.getForward() > 0.0F,
         event.getForward() < 0.0F,
         event.getStrafe() > 0.0F,
         event.getStrafe() < 0.0F,
         event.isJump(),
         event.isSneak(),
         event.isSprint()
        );
   }

   /** Автоспринт держит спринт только при движении вперёд. */
   @Unique
   private static boolean autoSprintSprint(float forward, boolean sprint) {
      Templar templar = Templar.getInstance();
      if (templar == null || templar.getModuleManager() == null) {
         return sprint;
      }

      AutoSprint autoSprint = templar.getModuleManager().find(AutoSprint.class);
      return autoSprint != null && autoSprint.isEnabled() ? forward > 0.0F : sprint;
   }

   /** Итоговый вектор хода за тик: модули могут его скорректировать. */
   @Redirect(method = "tick", at = @At(value = "NEW", target = "(FF)Lnet/minecraft/world/phys/Vec2;"))
   private Vec2 redirectVec2(float x, float y) {
      KeyboardInput me = (KeyboardInput)(Object)this;
      float forward = calculateImpulse(me.keyPresses.forward(), me.keyPresses.backward());
      float strafe = calculateImpulse(me.keyPresses.left(), me.keyPresses.right());
      Move event = new Move(forward, strafe, me.keyPresses.jump(), me.keyPresses.shift(), me.keyPresses.sprint(), false);
       event.post();
       TriggerBot.filterMovement(event);
        return new Vec2(event.getStrafe(), event.getForward());
   }

   @Inject(method = "tick", at = @At("TAIL"))
   private void templar$finishFreeCorrection(CallbackInfo ci) {
      KeyboardInput input = (KeyboardInput)(Object)this;
      Input corrected = KillAura.correctInput(input.keyPresses, input.getMoveVector());
      if (corrected != input.keyPresses) {
         input.keyPresses = corrected;
         input.moveVector = AuraFreeCorrection.movement(corrected);
      }
   }
}
