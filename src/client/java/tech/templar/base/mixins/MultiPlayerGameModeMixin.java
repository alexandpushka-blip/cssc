package tech.templar.base.mixins;

import tech.templar.base.event.EventPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tech.templar.base.event.Attack;
import tech.templar.base.event.Click;
import tech.templar.base.event.StartDestroyBlockEvent;
import tech.templar.base.event.GetContainerIdEvent;
import tech.templar.base.event.EntityInteractEvent;
import tech.templar.base.event.UseItemOnEvent;
import tech.templar.base.event.UseItemEvent;
import tech.templar.util.script.HmiPackManager;
import tech.templar.world.Rotation;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
   @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
   private void onInteractItem(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      UseItemEvent event = new UseItemEvent(hand);
      event.post();
      if (event.isCancelled()) {
         cir.setReturnValue(InteractionResult.FAIL);
      }
   }

   @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
   private void onClickSlotPre(int containerId, int slotNum, int buttonNum, ContainerInput containerInput, Player player, CallbackInfo ci) {
      if (!Click.skip) {
         Click event = new Click(containerId, slotNum, buttonNum, containerInput, EventPhase.PRE);
         event.post();
         if (event.isCancelled()) {
            ci.cancel();
         }
      }

      new GetContainerIdEvent(containerId, slotNum, buttonNum, containerInput, EventPhase.PRE).post();
      Click.skip = false;
   }

   @Inject(method = "handleContainerInput", at = @At("TAIL"))
   private void onClickSlotPost(int containerId, int slotNum, int buttonNum, ContainerInput containerInput, Player player, CallbackInfo ci) {
      if (!Click.skip) {
         new Click(containerId, slotNum, buttonNum, containerInput, EventPhase.POST).post();
      }

      new GetContainerIdEvent(containerId, slotNum, buttonNum, containerInput, EventPhase.POST).post();
      Click.skip = false;
   }

   @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
   private void onInteractBlockPre(LocalPlayer player, InteractionHand hand, BlockHitResult blockHit, CallbackInfoReturnable<InteractionResult> cir) {
      UseItemOnEvent event = new UseItemOnEvent(hand, blockHit, EventPhase.PRE);
      event.post();
      if (event.isCancelled()) {
         cir.setReturnValue(InteractionResult.FAIL);
      }
   }

   @Inject(method = "useItemOn", at = @At("RETURN"))
   private void onInteractBlockPost(LocalPlayer player, InteractionHand hand, BlockHitResult blockHit, CallbackInfoReturnable<InteractionResult> cir) {
      UseItemOnEvent event = new UseItemOnEvent(hand, blockHit, EventPhase.POST);
      event.post();
   }

   @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
   private void onInteractEntity(Player player, Entity entity, EntityHitResult hitResult, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      EntityInteractEvent event = new EntityInteractEvent(entity);
      event.post();
      if (event.isCancelled()) {
         cir.setReturnValue(InteractionResult.FAIL);
      }
   }

   @Inject(method = "startDestroyBlock", at = @At("HEAD"), cancellable = true)
   private void onStartDestroyBlock(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
      StartDestroyBlockEvent event = new StartDestroyBlockEvent(pos, direction);
      event.post();
      if (event.isCancelled()) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
   private void onAttack(Player player, Entity entity, CallbackInfo ci) {
      Attack event = new Attack(entity);
      event.post();
      if (event.isCancelled()) {
         ci.cancel();
      } else {
         if (HmiPackManager.active() && player == Minecraft.getInstance().player && player instanceof tech.templar.util.system.Mixin hmi) {
            hmi.hmi$prepareAttackSwing();
         }

      }
   }
}
