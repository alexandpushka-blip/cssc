package tech.templar.base.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ChatComponent.ChatGraphicsAccess;
import net.minecraft.client.gui.components.ChatComponent.DisplayMode;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.Templar;
import tech.templar.util.math.CoordinateHighlighter;
import tech.templar.ui.ScreenTransitionInterceptor;

@Mixin(ChatComponent.class)
public class ChatComponentMixin {
   @Shadow
   @Final
   private List<Line> trimmedMessages;
   @Shadow
   private int chatScrollbarPos;
   @Shadow
   private ChatScreen preservedScreen;
   @Shadow
   private int getLineHeight() {
      throw new AssertionError();
   }

   @Shadow
   private void addMessage(Component component, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag) {
      throw new AssertionError();
   }

   @WrapMethod(method = "addMessage")
   private void templar$dispatchMessageOnClientThread(
      Component component, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag, Operation<Void> original
   ) {
      Minecraft minecraft = Minecraft.getInstance();
      if (!minecraft.isSameThread()) {
         minecraft.execute(() -> this.addMessage(component, signature, source, tag));
      } else {
         original.call(new Object[]{component, signature, source, tag});
      }
   }

   @ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private Component templar$protectChat(Component message) {
      return CoordinateHighlighter.apply(message);
   }

   @Inject(method = "preserveCurrentChatScreen", at = @At("HEAD"), cancellable = true)
   private void templar$skipClosingChatPreservation(CallbackInfo ci) {
      if (ScreenTransitionInterceptor.isClosing(Minecraft.getInstance().gui.screen())) {
         this.preservedScreen = null;
         ci.cancel();
      }
   }

}
