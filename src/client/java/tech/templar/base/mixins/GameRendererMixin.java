package tech.templar.base.mixins;

import com.ferra13671.cometrenderer.CometRenderer;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.InteractionHand;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import tech.templar.Templar;
import tech.templar.util.render.CrmRuntime;
import tech.templar.util.render.UiFramebuffer;
import tech.templar.render.BlurProvider;
import tech.templar.render.UiProfiler;
import tech.templar.render.UiTextBatch;
import tech.templar.render.BlurAware;
import tech.templar.base.event.RenderOverlayEvent;
import tech.templar.base.event.RenderOverlayPostEvent;
import tech.templar.base.event.WorldRenderEvent;
import tech.templar.features.module.visuals.Hands;
import tech.templar.features.module.visuals.ViewModel;
import tech.templar.features.module.visuals.CustomWorld;
import tech.templar.render.TerrainWaveRenderer;
import tech.templar.render.hands.HandsRenderPipeline;
import tech.templar.features.module.visuals.Removals;
import tech.templar.ui.LoadingScreenRenderer;
import tech.templar.util.render.Glass;
import tech.templar.util.render.HidesHudUtil;
import tech.templar.render.RenderBootstrap;
import tech.templar.ui.TemplarScreen;
import tech.templar.render.OnRenderUtil;
import tech.templar.ui.SetGuiPassUtil;
import tech.templar.ui.SubmitRemoveButtonUtil;
import tech.templar.world.TargetUtil;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
   @Shadow
   @Final
   private Minecraft minecraft;
   @Shadow
   @Final
   private FeatureRenderDispatcher featureRenderDispatcher;
   @Shadow
   @Final
   private SubmitNodeStorage handAndScreenSubmitNodeStorage;
   @Unique
   private static ProjectionMatrixBuffer templar$worldProjection;

   @Inject(method = "render", at = @At("HEAD"))
   private void templar$profileFrameStart(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
      UiProfiler.beginFrame();
   }

   @Inject(method = "render", at = @At("RETURN"))
   private void templar$profileFrameEnd(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
      UiProfiler.endFrame();
   }

   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V", shift = Shift.AFTER))
   private void templar$modernSettings(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
      HidesHudUtil.afterGui();
   }

   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V", shift = Shift.BEFORE))
   public void modifyRenderBeforeGui(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
       BlurProvider blur = BlurAware.blurProvider();
       BlurAware.beginBlurFrame();
        // beginBlurFrame owns pause-only reuse. An open Click GUI still shows a live world.
      if (this.minecraft.player == null) {
         HidesHudUtil.beforeGui();
      } else {
         CometRenderer.setDefaultBlend();
         RenderBootstrap.getMainFramebuffer().bind(true);
         RenderBootstrap.clearSamplers();
         Templar.getInstance().getCrmInstance().setupUIMatrix();

         try {
            HidesHudUtil.prepareBackground();
            blur.prepareIfUsedLastFrame();
            RenderBootstrap.getMainFramebuffer().bind(true);
            new RenderOverlayEvent().post();
            new RenderOverlayPostEvent().post();
         } catch (Throwable throwable) {
            throwable.printStackTrace();
         } finally {
            Templar.getInstance().getCrmInstance().restoreUIMatrix();
         }

         HidesHudUtil.beforeGui();
      }
   }

   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V", shift = Shift.AFTER))
   private void templar$renderGuiItemOverlays(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
      if (HidesHudUtil.hidesHud()) {
         SubmitRemoveButtonUtil.clear();
      } else if (SubmitRemoveButtonUtil.hasPending()) {
         boolean matrixReady = false;
         boolean flag = false /* VF: Semaphore variable */;

         label80: {
            try {
               flag = true;

               CometRenderer.setDefaultBlend();
               RenderBootstrap.getMainFramebuffer().bind(true);
               RenderBootstrap.clearSamplers();
               Templar.getInstance().getCrmInstance().setupUIMatrix();
               matrixReady = true;
               SubmitRemoveButtonUtil.flush();
               flag = false;
               break label80;
            } catch (Throwable throwable) {
               throwable.printStackTrace();
               flag = false;
            } finally {
               if (flag) {
                  SubmitRemoveButtonUtil.clear();
                  if (matrixReady) {
                     Templar.getInstance().getCrmInstance().restoreUIMatrix();
                  }
               }
            }

            SubmitRemoveButtonUtil.clear();
            if (matrixReady) {
               Templar.getInstance().getCrmInstance().restoreUIMatrix();
            }

            return;
         }

         SubmitRemoveButtonUtil.clear();
         Templar.getInstance().getCrmInstance().restoreUIMatrix();
      }
   }

   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V", shift = Shift.BEFORE))
   public void templar$renderMenu(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
      Screen screen = this.minecraft.gui.screen();
      if (this.minecraft.player == null && screen instanceof TemplarScreen) {

         CometRenderer.setDefaultBlend();
         RenderBootstrap.getMainFramebuffer().bind(true);
         RenderBootstrap.clearSamplers();
         Templar.getInstance().getCrmInstance().setupUIMatrix();

         try {
            if (screen instanceof TemplarScreen menu) {
               menu.renderTemplar((float)this.minecraft.mouseHandler.xpos(), (float)this.minecraft.mouseHandler.ypos());
            }
         } finally {
            Templar.getInstance().getCrmInstance().restoreUIMatrix();
         }
      }
   }

   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;endFrame()V", shift = Shift.BEFORE))
   private void templar$renderLoadingOverlay(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
      if (this.minecraft.gui.overlay() instanceof LoadingOverlay overlay) {

         CometRenderer.setDefaultBlend();
         RenderBootstrap.getMainFramebuffer().bind(true);
         RenderBootstrap.clearSamplers();
         Templar.getInstance().getCrmInstance().setupUIMatrix();

         try {
            LoadingScreenRenderer.render(overlay);
         } finally {
            Templar.getInstance().getCrmInstance().restoreUIMatrix();
         }
      }
   }

   @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
   private void templar$removeHurtCamera(CallbackInfo ci) {
      if (Removals.active(Removals.HURT_CAMERA)) {
         ci.cancel();
      }
   }

   @Inject(method = "renderLevel", at = @At("HEAD"))
   private void templar$worldPassBegin(DeltaTracker deltaTracker, CallbackInfo ci) {
       SetGuiPassUtil.setGuiPass(false);
       TerrainWaveRenderer.beginFrame();
   }

   @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V", shift = Shift.BEFORE))
   private void templar$guiPassBegin(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
      SetGuiPassUtil.setGuiPass(true);
   }

   @Inject(
      method = "renderLevel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V",
         shift = Shift.AFTER
      )
   )
   public void modifyRenderLevelAfterRenderLevel(
      DeltaTracker deltaTracker,
      CallbackInfo ci,
      @Local(name = "modelViewMatrix") Matrix4fc modelViewMatrix,
      @Local(name = "projectionMatrix") Matrix4f projectionMatrix
   ) {
       if (this.minecraft.player != null) {
          UiFramebuffer.beginFrame();
          CustomWorld.renderClouds(modelViewMatrix, projectionMatrix);
          CustomWorld.applyAtmosphere(modelViewMatrix, projectionMatrix);
          CustomWorld.applyWetWorld(modelViewMatrix, projectionMatrix);
          CustomWorld.applyBlizzard(modelViewMatrix, projectionMatrix);
         CometRenderer.setDefaultBlend();
         RenderBootstrap.getMainFramebuffer().bind(true);
         RenderBootstrap.clearSamplers();
         RenderSystem.getModelViewStack().pushMatrix().mul(modelViewMatrix);
         if (templar$worldProjection == null) {
            templar$worldProjection = new ProjectionMatrixBuffer("templar-world");
         }

         RenderSystem.backupProjectionMatrix();
         RenderSystem.setProjectionMatrix(templar$worldProjection.getBuffer(projectionMatrix), ProjectionType.PERSPECTIVE);
         OnRenderUtil.onRender(modelViewMatrix, projectionMatrix);

         try {
            new WorldRenderEvent().post();
         } catch (Throwable throwable) {
            throwable.printStackTrace();
         } finally {
            RenderSystem.restoreProjectionMatrix();
            RenderSystem.getModelViewStack().popMatrix();
         }

         CometRenderer.setDefaultBlend();
         RenderBootstrap.getMainFramebuffer().bind(true);
         RenderBootstrap.clearSamplers();
      }
   }

   @Inject(
      method = "renderLevel",
      at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=hand")
   )
   private void onRenderWorld(
      DeltaTracker deltaTracker,
      CallbackInfo ci,
      @Local(name = "modelViewMatrix") Matrix4fc modelViewMatrix,
      @Local(name = "projectionMatrix") Matrix4f projectionMatrix
   ) {
      OnRenderUtil.onRender(modelViewMatrix, projectionMatrix);
   }

   @Inject(method = "mainRenderTarget", at = @At("RETURN"), cancellable = true)
   private void templar$handsMainRenderTarget(CallbackInfoReturnable<RenderTarget> cir) {
      if (TargetUtil.isCapturing()) {
         cir.setReturnValue(TargetUtil.target());
      } else if (Hands.HANDS_CAPTURING && Hands.HANDS_CAPTURE_TARGET != null) {
         cir.setReturnValue(Hands.HANDS_CAPTURE_TARGET);
      }
   }

   @Inject(
      method = "renderLevel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(Lnet/minecraft/client/renderer/state/level/CameraRenderState;FLorg/joml/Matrix4fc;)V",
         shift = Shift.BEFORE
      )
   )
   private void templar$flushBeforeHandsCapture(DeltaTracker deltaTracker, CallbackInfo ci) {
      Hands hands = this.templar$handsModule();
      if (ViewModel.editorWantsHands() || hands != null && hands.isCaptureNeededOrModuleActive()) {
         this.featureRenderDispatcher.renderAllFeatures(this.handAndScreenSubmitNodeStorage);
      }
   }

   @Inject(
      method = "renderLevel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(Lnet/minecraft/client/renderer/state/level/CameraRenderState;FLorg/joml/Matrix4fc;)V",
         shift = Shift.AFTER
      )
   )
   private void templar$compositeHandsCapture(DeltaTracker deltaTracker, CallbackInfo ci) {
      Hands hands = this.templar$handsModule();
      if (hands != null && Hands.HANDS_CAPTURING) {
         this.featureRenderDispatcher.renderAllFeatures(this.handAndScreenSubmitNodeStorage);
         hands.stopCapture();
      }
   }

   @WrapMethod(method = "renderItemInHand")
   private void templar$viewModelHands(CameraRenderState camera, float partialTick, Matrix4fc projection, Operation<Void> original) {
      ViewModel.editorBeforeHands();
      if (!ViewModel.editorWantsHands() || !TargetUtil.beginCapture()) {
         original.call(camera, partialTick, projection);
         return;
      }

      try {
         original.call(camera, partialTick, projection);
         this.featureRenderDispatcher.renderAllFeatures(this.handAndScreenSubmitNodeStorage);
      } finally {
         TargetUtil.endCapture();
      }

      Hands hands = this.templar$handsModule();
      if (hands != null && hands.isCaptureNeededOrModuleActive()) {
         HandsRenderPipeline.INSTANCE.render(TargetUtil.target(), this.minecraft.gameRenderer.mainRenderTarget(), hands);
      } else {
         TargetUtil.restoreVanillaHands();
      }
      ViewModel.handsCaptured();
   }

   @Unique
   private Hands templar$handsModule() {
      Templar client = Templar.getInstance();
      if (client == null || client.getModuleManager() == null) {
         return null;
      }

      return client.getModuleManager().find(Hands.class);
   }

}
