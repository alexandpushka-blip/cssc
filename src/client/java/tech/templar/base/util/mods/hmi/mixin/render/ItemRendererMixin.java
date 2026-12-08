package tech.templar.base.util.mods.hmi.mixin.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.MatrixUtil;
import java.util.IdentityHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer.Submit;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad.MaterialInfo;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HangingSignBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tech.templar.render.HeldItemBatch;
import tech.templar.util.ui.Context;
import tech.templar.util.cache.HandAddonCaches;
import tech.templar.render.ItemModelCache;
import tech.templar.render.HandRenderOverrides;
import tech.templar.util.script.HmiPackManager;
import tech.templar.util.render.Submitting;

@Mixin(ItemFeatureRenderer.class)
public abstract class ItemRendererMixin {
   @Unique
   private ItemStack hmi$currentItem = null;
   @Unique
   private final PoseStack hmi$scratchPose = new PoseStack();
   @Unique
   private final QuadInstance hmi$scratchQuad = new QuadInstance();
   @Unique
   private RenderType hmi$lastType;
   @Unique
   private VertexConsumer hmi$lastBuilder;
   @Unique
   private Submitting hmi$binding;

   @Unique
   private VertexConsumer hmi$vertexBuilder(RenderType renderType) {
      if (this.hmi$lastType != renderType) {
         this.hmi$lastType = renderType;
         this.hmi$lastBuilder = ((RenderTypeFeatureRendererAccessor)this).hmi$getVertexBuilder(renderType);
      }

      return this.hmi$lastBuilder;
   }

   @Unique
   private static int hmi$getTint(int[] tints, int index) {
      return index >= 0 && index < tints.length ? tints[index] : -1;
   }

   @Inject(method = "prepareSubmit", at = @At("HEAD"), cancellable = true)
   private void hmi$prepareSubmit(Submit submit, boolean foil, CallbackInfo ci) {
      Submitting binding = HeldItemBatch.get(submit.pose());
      if (HmiPackManager.active() && binding != null) {
         this.hmi$currentItem = binding.item;
         this.hmi$binding = binding;
         this.hmi$lastType = null;
         this.hmi$lastBuilder = null;
         HandRenderOverrides.modelPartAnimator.restore(binding.poses);
         if (binding.poses == null) {
            this.hmi$runScripts(binding.context);
            binding.poses = HandRenderOverrides.modelPartAnimator.snapshot();
         }

         if (binding.poses.isEmpty() && !this.hmi$isHangingSign() && hmi$opaqueOnly(submit)) {
            this.hmi$currentItem = null;
            this.hmi$binding = null;
         } else {
            if (foil) {
               this.hmi$renderFoil(submit);
               HandRenderOverrides.modelPartAnimator.clear();
            } else if (submit.outlineColor() != 0) {
               this.hmi$renderOutline(submit);
            } else {
               this.hmi$renderMain(submit);
            }

            HandRenderOverrides.modelPartAnimator.clear();
            this.hmi$binding = null;
            ci.cancel();
         }
      }
   }

   @Unique
   private Pose hmi$posedQuad(Submit submit, int index) {
      boolean reused = submit.foilType() != FoilType.NONE || submit.outlineColor() != 0;
      Pose[] cached = null;
      if (reused) {
         if (this.hmi$binding.posedQuads == null) {
            this.hmi$binding.posedQuads = new IdentityHashMap<>();
         }

         cached = this.hmi$binding.posedQuads.get(submit.quads());
         if (cached == null) {
            cached = new Pose[submit.quads().size()];
            this.hmi$binding.posedQuads.put(submit.quads(), cached);
         }

         if (cached[index] != null) {
            return cached[index];
         }
      }

      this.hmi$scratchPose.last().set(submit.pose());
      HandRenderOverrides.modelPartAnimator.applyPoses(index, this.hmi$scratchPose);
      if (cached != null) {
         cached[index] = this.hmi$scratchPose.last().copy();
         return cached[index];
      } else {
         return this.hmi$scratchPose.last();
      }
   }

   @Unique
   private static boolean hmi$opaqueOnly(Submit submit) {
      for (BakedQuad quad : submit.quads()) {
         if (quad.materialInfo().layer() == ChunkSectionLayer.TRANSLUCENT) {
            return false;
         }
      }

      return true;
   }

   @Unique
   private void hmi$runScripts(Context context) {
      Minecraft minecraft = Minecraft.getInstance();
      AbstractClientPlayer player = minecraft.player;
      HandAddonCaches.itemModelCache.executeModel(context, this.hmi$currentItem, player, HandRenderOverrides.modelPartAnimator);

      for (ItemModelCache cache : HandAddonCaches.itemModelAddonsCache) {
         cache.executeModel(context, this.hmi$currentItem, player, HandRenderOverrides.modelPartAnimator);
      }
   }

   @Unique
   private void hmi$renderMain(Submit submit) {
      QuadInstance quadInstance = this.hmi$scratchQuad;
      quadInstance.setLightCoords(submit.lightCoords());
      quadInstance.setOverlayCoords(this.hmi$isHangingSign() ? OverlayTexture.NO_OVERLAY : submit.overlayCoords());

      for (int pass = 0; pass < 2; pass++) {
         boolean translucentPass = pass == 1;
         int index = 0;

         for (BakedQuad quad : submit.quads()) {
            MaterialInfo material = quad.materialInfo();
            if (material.layer() == ChunkSectionLayer.TRANSLUCENT != translucentPass) {
               index++;
            } else {
               RenderType renderType = material.itemRenderType();
               quadInstance.setColor(material.isTinted() ? hmi$getTint(submit.tintLayers(), material.tintIndex()) : -1);
               this.hmi$vertexBuilder(renderType).putBakedQuad(this.hmi$posedQuad(submit, index), quad, quadInstance);
               index++;
            }
         }
      }
   }

   @Unique
   private void hmi$renderOutline(Submit submit) {
      QuadInstance quadInstance = this.hmi$scratchQuad;
      quadInstance.setLightCoords(submit.lightCoords());
      quadInstance.setOverlayCoords(this.hmi$isHangingSign() ? OverlayTexture.NO_OVERLAY : submit.overlayCoords());
      int index = 0;

      for (BakedQuad quad : submit.quads()) {
         RenderType renderType = (RenderType)quad.materialInfo().itemRenderType().outline().orElse(null);
         if (renderType != null) {
            quadInstance.setColor(submit.outlineColor());
            this.hmi$vertexBuilder(renderType).putBakedQuad(this.hmi$posedQuad(submit, index), quad, quadInstance);
         }

         index++;
      }
   }

   @Unique
   private void hmi$renderFoil(Submit submit) {
      FoilType foilType = submit.foilType();
      if (foilType != FoilType.NONE) {
         Pose basePose = submit.pose();
         Pose foilDecalPose = null;
         if (foilType == FoilType.SPECIAL) {
            foilDecalPose = basePose.copy();
            if (submit.displayContext() == ItemDisplayContext.GUI) {
               MatrixUtil.mulComponentWise(foilDecalPose.pose(), 0.5F);
            } else if (submit.displayContext().firstPerson()) {
               MatrixUtil.mulComponentWise(foilDecalPose.pose(), 0.75F);
            }
         }

         QuadInstance quadInstance = this.hmi$scratchQuad;
         quadInstance.setLightCoords(submit.lightCoords());
         quadInstance.setOverlayCoords(this.hmi$isHangingSign() ? OverlayTexture.NO_OVERLAY : submit.overlayCoords());
         quadInstance.setColor(-1);
         boolean shaderTransparency = Minecraft.getInstance().gameRenderer.gameRenderState().useShaderTransparency();
         VertexConsumer opaqueFoil = null;
         VertexConsumer translucentFoil = null;
         int index = 0;

         for (BakedQuad quad : submit.quads()) {
            RenderType renderType = quad.materialInfo().itemRenderType();
            boolean transparent = shaderTransparency && renderType.outputTarget() == OutputTarget.ITEM_ENTITY_TARGET;
            VertexConsumer foilBuffer = transparent ? translucentFoil : opaqueFoil;
            if (foilBuffer == null) {
               foilBuffer = this.hmi$vertexBuilder(transparent ? RenderTypes.glintTranslucent() : RenderTypes.glint());
               if (foilDecalPose != null) {
                  foilBuffer = new SheetedDecalTextureGenerator(foilBuffer, foilDecalPose, 0.0078125F);
               }

               if (transparent) {
                  translucentFoil = foilBuffer;
               } else {
                  opaqueFoil = foilBuffer;
               }
            }

            foilBuffer.putBakedQuad(this.hmi$posedQuad(submit, index), quad, quadInstance);
            index++;
         }
      }
   }

   @Unique
   private boolean hmi$isHangingSign() {
      return this.hmi$currentItem != null && !this.hmi$currentItem.isEmpty() && Block.byItem(this.hmi$currentItem.getItem()) instanceof HangingSignBlock;
   }
}
