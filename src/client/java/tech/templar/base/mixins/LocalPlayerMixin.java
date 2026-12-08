package tech.templar.base.mixins;
import tech.templar.world.Entity;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Input;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import tech.templar.features.module.combat.KillAura;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.Templar;
import tech.templar.features.module.movement.AutoSprint;
import tech.templar.features.module.movement.NoSlow;
import tech.templar.features.module.player.NoPush;
import tech.templar.base.event.PreMotionEvent;
import tech.templar.base.event.PostMotionEvent;
import tech.templar.base.event.PostPlayerTickEvent;
import tech.templar.base.event.Event;
import tech.templar.base.event.GetEntityHitResultEvent;
import tech.templar.base.event.EventBus;
import tech.templar.world.Rotation;
import tech.templar.base.event.SetConditionEvent;
import tech.templar.base.event.SkipEvent;
import tech.templar.util.net.Sprint;

@Mixin(LocalPlayer.class)
public class LocalPlayerMixin {
   @ModifyExpressionValue(method = "sendPosition", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/player/LocalPlayer;getYRot()F"))
   private float templar$movementPacketYaw(float original) {
      return KillAura.movementYaw(original);
   }

   @ModifyExpressionValue(method = "tick", at = @At(value = "NEW",
      target = "(Lnet/minecraft/world/entity/player/Input;)Lnet/minecraft/network/protocol/game/ServerboundPlayerInputPacket;"))
   private ServerboundPlayerInputPacket templar$serverForwardReset(ServerboundPlayerInputPacket original) {
      Input input = KillAura.serverInput(original.input());
      return input == original.input() ? original : new ServerboundPlayerInputPacket(input);
   }

   @ModifyExpressionValue(method = "sendIsSprintingIfNeeded", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/player/LocalPlayer;isSprinting()Z"))
   private boolean templar$serverSprintReset(boolean original) {
      return KillAura.serverSprinting(original);
   }

   @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/TickThrottler;tick()V", shift = Shift.AFTER), cancellable = true)
   private void onTick(CallbackInfo ci) {
      if (!SkipEvent.skip) {
         Event event = new SkipEvent().post();
         if (event.isCancelled()) {
            ci.cancel();
         }
      }

      SkipEvent.skip = false;
   }

   @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;tick()V", shift = Shift.AFTER))
   private void onTickPost(CallbackInfo ci) {
      new PostPlayerTickEvent().post();
   }

   @Inject(method = "sendPosition", at = @At("TAIL"))
   private void onSendPositionPost(CallbackInfo ci) {
      EventBus.post(new PostMotionEvent());
   }

   @Inject(method = "sendPosition", at = @At("HEAD"))
   private void onSendPositionPre(CallbackInfo ci) {
      KillAura.flushServerInput();
      EventBus.post(new PreMotionEvent());
   }

   @ModifyExpressionValue(
      method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"
      )
   )
   private static EntityHitResult templar$crosshairTarget(EntityHitResult original) {
      if (original == null) {
         return null;
      }

      GetEntityHitResultEvent event = new GetEntityHitResultEvent(original);
      event.post();
      return event.isCancelled() ? null : original;
   }

   @Inject(method = "suffocatesAt", at = @At("HEAD"), cancellable = true)
   private void templar$noPushBlocks(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
      NoPush noPush = Templar.getInstance().getModuleManager().find(NoPush.class);
      if (noPush != null && noPush.isEnabled() && noPush.getObjects().isEnabled("Блоки")) {
         cir.setReturnValue(false);
      }
   }

   @ModifyExpressionValue(method = "modifyInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;itemUseSpeedMultiplier()F"))
   private float templar$noSlowMultiplier(float original) {
      NoSlow noSlow = Templar.getInstance().getModuleManager().find(NoSlow.class);
      return noSlow != null && noSlow.isEnabled() ? noSlow.modifyItemUseMultiplier(original) : original;
   }

   @Inject(method = "isSlowDueToUsingItem", at = @At("HEAD"), cancellable = true)
   private void templar$noSlowSprintGate(CallbackInfoReturnable<Boolean> cir) {
      NoSlow noSlow = Templar.getInstance().getModuleManager().find(NoSlow.class);
      if (noSlow != null && noSlow.isEnabled() && noSlow.shouldIgnoreItemSlowdown()) {
         cir.setReturnValue(false);
      }
   }

   @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;canStartSprinting()Z"))
   private boolean onCanStartSprinting(LocalPlayer instance, Operation<Boolean> original) {
      SetConditionEvent event = new SetConditionEvent((Boolean)original.call(new Object[]{instance}));
      event.post();
      return event.isCondition();
   }

   @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;shouldStopRunSprinting()Z"))
   private boolean shouldStopRunSprinting(LocalPlayer instance, Operation<Boolean> original) {
      Sprint event = new Sprint(true);
      event.post();
      return (Boolean)original.call(new Object[]{instance}) || !event.isSprinting();
   }

   @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;shouldStopSwimSprinting()Z"))
   private boolean shouldStopSwimSprinting(LocalPlayer instance, Operation<Boolean> original) {
      Sprint event = new Sprint(true);
      event.post();
      return (Boolean)original.call(new Object[]{instance}) || !event.isSprinting();
   }

   @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Input;sprint()Z"))
   private boolean onSprint(Input instance, Operation<Boolean> original) {
      LocalPlayer me = (LocalPlayer)(Object)this;
      boolean baseSprint = (Boolean)original.call(new Object[]{instance});
      boolean sprintValue = Templar.getInstance().getModuleManager().find(AutoSprint.class).isEnabled() ? me.input.keyPresses.forward() : baseSprint;
      Sprint event = new Sprint(sprintValue);
      event.post();
      return event.isSprinting();
   }
}
