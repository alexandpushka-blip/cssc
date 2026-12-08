package tech.templar.base.mixins;

import java.util.function.Consumer;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.util.render.TransitionFrameAccess;
import tech.templar.ui.GuiTransitionState;

@Mixin(GuiRenderState.class)
public class GuiTransitionStateMixin implements TransitionFrameAccess {
   @Unique
   private final GuiTransitionState templar$frame = new GuiTransitionState();

   @Override
   public GuiTransitionState templar$transitionFrame() {
      return this.templar$frame;
   }

   @Inject(method = "addGuiElement", at = @At("HEAD"))
   private void templar$element(GuiElementRenderState state, CallbackInfo ci) {
      this.templar$frame.tag(state);
      if (this.templar$frame.capturing()) {
         this.templar$frame.record(target -> target.addGuiElement(state));
      }
   }

   @Inject(method = "addItem", at = @At("HEAD"))
   private void templar$item(GuiItemRenderState state, CallbackInfo ci) {
      this.templar$frame.tag(state);
      if (this.templar$frame.capturing()) {
         this.templar$frame.record(target -> target.addItem(state));
      }
   }

   @Inject(method = "addText", at = @At("HEAD"))
   private void templar$text(GuiTextRenderState state, CallbackInfo ci) {
      this.templar$frame.tag(state);
      if (this.templar$frame.capturing()) {
         this.templar$frame.record(target -> target.addText(state));
      }
   }

   @Inject(method = "addPicturesInPictureState", at = @At("HEAD"))
   private void templar$preview(PictureInPictureRenderState state, CallbackInfo ci) {
      this.templar$frame.tag(state);
      if (this.templar$frame.capturing()) {
         this.templar$frame.record(target -> target.addPicturesInPictureState(state));
      }
   }

   @Inject(method = "nextStratum", at = @At("HEAD"))
   private void templar$stratum(CallbackInfo ci) {
      if (this.templar$frame != null) {
         this.templar$frame.record(GuiRenderState::nextStratum);
      }
   }

   @Inject(method = "addBlitToCurrentLayer", at = @At("HEAD"))
   private void templar$blit(BlitRenderState state, CallbackInfo ci) {
      this.templar$frame.tag(state);
   }

   @Inject(method = "addGlyphToCurrentLayer", at = @At("HEAD"))
   private void templar$glyph(GuiElementRenderState state, CallbackInfo ci) {
      this.templar$frame.tag(state);
   }

   @ModifyVariable(method = "forEachItem", at = @At("HEAD"), argsOnly = true)
   private Consumer<GuiItemRenderState> templar$prepareItems(Consumer<GuiItemRenderState> consumer) {
      return this.templar$frame.preparing(consumer);
   }

   @ModifyVariable(method = "forEachText", at = @At("HEAD"), argsOnly = true)
   private Consumer<GuiTextRenderState> templar$prepareText(Consumer<GuiTextRenderState> consumer) {
      return this.templar$frame.preparing(consumer);
   }

   @ModifyVariable(method = "forEachPictureInPicture", at = @At("HEAD"), argsOnly = true)
   private Consumer<PictureInPictureRenderState> templar$preparePreviews(Consumer<PictureInPictureRenderState> consumer) {
      return this.templar$frame.preparing(consumer);
   }

   @Inject(method = "reset", at = @At("HEAD"))
   private void templar$reset(CallbackInfo ci) {
      this.templar$frame.reset();
   }
}
