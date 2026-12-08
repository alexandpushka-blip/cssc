package tech.templar.base.mixins;
import tech.templar.base.event.Packet;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.Templar;
import tech.templar.features.command.CommandList;
import tech.templar.base.event.PlayerPositionEvent;
import tech.templar.world.IsHolyWorldUtil;
import tech.templar.base.event.EventPhase;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
   @Inject(method = "handleSystemChat", at = @At("HEAD"))
   private void templar$trackPvpMode(ClientboundSystemChatPacket packet, CallbackInfo ci) {
      IsHolyWorldUtil.handleSystemMessage(packet.content());
   }

   @Inject(method = "sendUnattendedCommand", at = @At("HEAD"), cancellable = true)
   private void onRunClickCommand(String command, Screen screenAfterCommand, CallbackInfo ci) {
      if (command != null) {
         if (command.startsWith(".")) {
            for (CommandList abstractCommand : Templar.getInstance().getCommandManager().getCommandList()) {
               abstractCommand.handleClickEvent(command);
            }

            ci.cancel();
         }
      }
   }

   @Inject(
      method = "handleMovePlayer",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/Connection;send(Lnet/minecraft/network/protocol/Packet;)V",
         ordinal = 0,
         shift = Shift.BEFORE
      )
   )
   private void onHandleMovePre(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
      PlayerPositionEvent event = new PlayerPositionEvent(EventPhase.PRE);
      event.post();
   }

   @Inject(
      method = "handleMovePlayer",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;send(Lnet/minecraft/network/protocol/Packet;)V", ordinal = 1, shift = Shift.AFTER)
   )
   private void onHandleMovePost(ClientboundPlayerPositionPacket packet, CallbackInfo ci) {
      PlayerPositionEvent event = new PlayerPositionEvent(EventPhase.POST);
      event.post();
   }
}
