package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuSurface;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PreferredGraphicsApi;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.util.render.CrmRuntime;
import tech.templar.base.event.UpdateEvent;
import tech.templar.base.event.ContinueAttackEvent;
import tech.templar.base.event.TickEvent;
import tech.templar.base.event.TickPostEvent;
import tech.templar.base.event.TickStartEvent;
import tech.templar.base.event.ScreenCheckEvent;
import tech.templar.base.event.AttackInputEvent;
import tech.templar.base.event.Event;
import tech.templar.base.event.BlockDamageEvent;
import tech.templar.base.event.ItemUseEvent;
import tech.templar.base.event.AttackUpdateEvent;
import tech.templar.base.event.StartAttackEvent;
import tech.templar.base.event.Hotbar;
import tech.templar.ui.ScreenTransitionInterceptor;
import tech.templar.base.event.SetPressedEvent;
import tech.templar.base.event.EventPhase;
import tech.templar.Templar;

@Mixin(Minecraft.class)
public class MinecraftMixin {
   @Shadow
   private GpuSurface windowSurface;
   @Unique
   private static final Logger TEMPLAR$LOGGER = LoggerFactory.getLogger("Templar/DirectorySearch");
   @Unique
   private static final AtomicBoolean TEMPLAR$DIRECTORY_SEARCH_STARTED = new AtomicBoolean();
   private static final long GAME_UPDATE_STEP_NS = 4166666L;
   private static final long MAX_FRAME_DELTA_NS = 25000000L;
   private static final int MAX_UPDATES_PER_FRAME = 4;
   @Unique
   private long lastHookTime = Util.getNanos();
   @Unique
   private long accumulatedUpdateNanos;

   @Inject(method = "close", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;close()V"))
   private void templar$closeCrmResources(CallbackInfo ci) {
      CrmRuntime.shutdown();
   }

   @Inject(method = "close", at = @At("HEAD"))
   private void templar$finishAcquiredFrame(CallbackInfo ci) {
      if (this.windowSurface != null && this.windowSurface.isAcquired()) {
         CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
         if (!((GpuSurfaceAccessor)this.windowSurface).templar$hasBlittedTexture()) {
            this.windowSurface.blitFromTexture(encoder, Minecraft.getInstance().gameRenderer.mainRenderTarget().getColorTextureView());
         }

         encoder.submit();
         this.windowSurface.present();
      }
   }

   @ModifyExpressionValue(
      method = "<init>",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/main/GameConfig$GameData;forcedGraphicsApi:Lnet/minecraft/client/PreferredGraphicsApi;")
   )
   private PreferredGraphicsApi templar$openGlBackend(PreferredGraphicsApi original) {
      if (Boolean.getBoolean("templar.vulkanAudit")) {
         return PreferredGraphicsApi.VULKAN;
      } else {
         return CrmRuntime.active() ? original : PreferredGraphicsApi.OPENGL;
      }
   }

   @Inject(method = "tick", at = @At("HEAD"))
   private void onTick(CallbackInfo ci) {
      new TickStartEvent().post();
      new TickEvent().post();
      new TickPostEvent().post();
   }

   @Inject(method = "setLevel", at = @At("HEAD"))
   private void templar$closeClickGuiOnLevelChange(net.minecraft.client.multiplayer.ClientLevel level, CallbackInfo ci) {
      Templar templar = Templar.getInstance();
      if (templar != null && templar.getClickGui() != null) {
         templar.getClickGui().closeImmediately();
      }
   }

   @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
   private void templar$closeClickGuiOnDisconnect(Screen screen, boolean transferring, boolean saving, CallbackInfo ci) {
      Templar templar = Templar.getInstance();
      if (templar != null && templar.getClickGui() != null) {
         templar.getClickGui().closeImmediately();
      }
   }

   @Inject(method = "tick", at = @At("TAIL"))
   private void templar$finishScreenTransition(CallbackInfo ci) {
      ScreenTransitionInterceptor.tick();
   }

   @Redirect(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"))
   private void onSlotChange(Inventory instance, int selected) {
      Hotbar event = new Hotbar(selected);
      event.post();
      if (!event.isCancelled()) {
         instance.setSelectedSlot(selected);
      }
   }

   @Redirect(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;consumeClick()Z", ordinal = 11))
   private boolean templar$attackConsumeClick(KeyMapping instance) {
      SetPressedEvent event = new SetPressedEvent(instance.consumeClick());
      event.post();
      return event.isPressed();
   }

   @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
   private void handleblockbreaking(boolean down, CallbackInfo ci) {
      ContinueAttackEvent event = new ContinueAttackEvent();
      event.post();
      if (event.isCancelled()) {
         ci.cancel();
      }
   }

   @Redirect(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;continueAttack(Z)V"))
   private void redirectContinueAttack(Minecraft instance, boolean down, @Local(name = "instantAttack") boolean instantAttack) {
      Event event = new AttackInputEvent().post();
      if (event.isCancelled()) {
         instance.continueAttack(!instantAttack);
      } else {
         instance.continueAttack(down);
      }
   }

   @WrapOperation(
      method = "tick",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;screen()Lnet/minecraft/client/gui/screens/Screen;", ordinal = 1)
   )
   private Screen redirectHandleBinds(Gui instance, Operation<Screen> original) {
      Event event = new ScreenCheckEvent().post();
      return event.isCancelled() ? null : (Screen)original.call(new Object[]{instance});
   }
   @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
   private void onUseItemPre(CallbackInfo ci) {
      Event event = new ItemUseEvent(EventPhase.PRE).post();
      if (event.isCancelled()) {
         ci.cancel();
      }
   }

   @Inject(method = "startUseItem", at = @At("RETURN"))
   private void onUseItemPost(CallbackInfo ci) {
      new ItemUseEvent(EventPhase.POST).post();
   }

   @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
   private void onAttackPre(CallbackInfoReturnable<Boolean> cir) {
      Event event = new StartAttackEvent(EventPhase.PRE).post();
      if (event.isCancelled()) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "startAttack", at = @At("RETURN"))
   private void onAttackPost(CallbackInfoReturnable<Boolean> cir) {
      new StartAttackEvent(EventPhase.POST).post();
   }

   @Inject(method = "continueAttack", at = @At("HEAD"))
   private void onContinueAttackPre(boolean down, CallbackInfo ci) {
      new AttackUpdateEvent(EventPhase.PRE).post();
   }

   @Inject(method = "continueAttack", at = @At("RETURN"))
   private void onContinueAttackPost(boolean down, CallbackInfo ci) {
      new AttackUpdateEvent(EventPhase.POST).post();
   }

   @Inject(
      method = "continueAttack",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;continueDestroyBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
         shift = Shift.BEFORE
      )
   )
   private void onBlockDamagePre(boolean down, CallbackInfo ci, @Local(name = "pos") BlockPos pos, @Local(name = "direction") Direction direction) {
      new BlockDamageEvent(pos, direction, EventPhase.PRE).post();
   }

   @Inject(
      method = "continueAttack",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;continueDestroyBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
         shift = Shift.AFTER
      )
   )
   private void onBlockDamagePost(boolean down, CallbackInfo ci, @Local(name = "pos") BlockPos pos, @Local(name = "direction") Direction direction) {
      new BlockDamageEvent(pos, direction, EventPhase.POST).post();
   }

   @Inject(method = "renderFrame", at = @At("HEAD"))
   private void render(boolean advanceGameTime, CallbackInfo ci) {
      long timeNano = Util.getNanos();
      long deltaTime = Math.clamp(timeNano - this.lastHookTime, 0L, 25000000L);
      this.lastHookTime = timeNano;
      this.accumulatedUpdateNanos += deltaTime;
      int calls = (int)(this.accumulatedUpdateNanos / 4166666L);
      if (calls > 4) {
         calls = 4;
         this.accumulatedUpdateNanos = 0L;
      } else {
         this.accumulatedUpdateNanos -= calls * 4166666L;
      }

      for (int i = 0; i < calls; i++) {
         new UpdateEvent().post();
      }
   }
}
