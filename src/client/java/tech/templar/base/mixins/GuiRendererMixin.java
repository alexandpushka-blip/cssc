package tech.templar.base.mixins;

import com.ferra13671.cometrenderer.CometRenderer;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.Templar;
import tech.templar.util.render.CrmRuntime;
import tech.templar.render.OpacityVertexConsumer;
import tech.templar.render.GlyphBatchScope;
import tech.templar.util.render.AnimationSlotBudget;
import tech.templar.base.event.Render2DEvent;
import tech.templar.util.render.HidesHudUtil;
import tech.templar.render.RenderBootstrap;
import tech.templar.ui.GuiTransitionState;
import tech.templar.ui.SetGuiPassUtil;

@Mixin(GuiRenderer.class)
public class GuiRendererMixin {
   @WrapMethod(method = "prepareItemElements")
   private void templar$batchGuiItemAtlas(Operation<Void> original) {
      AnimationSlotBudget.begin();
      boolean scope = false;

      try {
         scope = GlyphBatchScope.begin();
         original.call(new Object[0]);
      } finally {
         try {
            if (scope) {
               GlyphBatchScope.end();
            }
         } finally {
            AnimationSlotBudget.end();
         }
      }
   }

   @WrapOperation(
      method = "addElementToMesh",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/state/gui/GuiElementRenderState;buildVertices(Lcom/mojang/blaze3d/vertex/VertexConsumer;)V"
      )
   )
   private void templar$fadeScreenElement(GuiElementRenderState element, VertexConsumer vertices, Operation<Void> original) {
      float opacity = GuiTransitionState.of(((IGuiRenderer)this).templar$renderState()).opacity(element);
      original.call(
         new Object[]{
            element,
            opacity >= 0.999F ? vertices : new OpacityVertexConsumer(vertices, opacity, element.pipeline() == RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA)
         }
      );
   }

   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   @Inject(method = "render", at = @At("HEAD"))
   private void templar$renderHud(CallbackInfo ci) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player == null) {
         SetGuiPassUtil.discardPending();
      } else if (!(minecraft.gui.overlay() instanceof LoadingOverlay) && !HidesHudUtil.hidesHud()) {
         boolean matrixReady = false;
         boolean flag = false /* VF: Semaphore variable */;

         label69: {
            label68: {
               try {
                  flag = true;

                  CometRenderer.setDefaultBlend();
                  RenderBootstrap.getMainFramebuffer().bind(true);
                  RenderBootstrap.clearSamplers();
                  Templar.getInstance().getCrmInstance().setupUIMatrix();
                  matrixReady = true;
                  new Render2DEvent().post();
                  flag = false;
                  break label68;
               } catch (Throwable throwable) {
                  throwable.printStackTrace();
                  flag = false;
               } finally {
                  if (flag) {
                     if (matrixReady) {
                        Templar.getInstance().getCrmInstance().restoreUIMatrix();
                     }
                  }
               }

               if (matrixReady) {
                  Templar.getInstance().getCrmInstance().restoreUIMatrix();
               }
               break label69;
            }

            Templar.getInstance().getCrmInstance().restoreUIMatrix();
         }

         SetGuiPassUtil.flush(((IGuiRenderer)this).templar$renderState());
      } else {
         SetGuiPassUtil.discardPending();
      }
   }
}
