package tech.templar.render;
import tech.templar.util.render.ItemAnimationRetainer;
import tech.templar.util.ui.Entry;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class ItemRenderQueue {
   public static final int CAPACITY = 256;
   public final ItemStackRenderState[] states = new ItemStackRenderState[256];
   public final int[] xs = new int[256];
   public final int[] ys = new int[256];
   public final boolean[] clears = new boolean[256];
   public final boolean[] blockLight = new boolean[256];
   public final ItemAnimationRetainer bounds = new ItemAnimationRetainer();
   public final GpuTexture texture;
   public final GpuTexture depthTexture;
   public final GpuTextureView textureView;
   public final GpuTextureView depthTextureView;
   public final int textureSize;
   public final int slotSize;
   public final PoseStack pose;
   public final Projection projection;
   public final ProjectionMatrixBuffer projectionBuffer;
   public final SubmitNodeStorage storage;
   public final FeatureRenderDispatcher dispatcher;
   public int size;
   public boolean projectionReady;

   public ItemRenderQueue(
      GpuTexture texture,
      GpuTexture depthTexture,
      GpuTextureView textureView,
      GpuTextureView depthTextureView,
      int textureSize,
      int slotSize,
      PoseStack pose,
      Projection projection,
      ProjectionMatrixBuffer projectionBuffer,
      SubmitNodeStorage storage,
      FeatureRenderDispatcher dispatcher
   ) {
      this.texture = texture;
      this.depthTexture = depthTexture;
      this.textureView = textureView;
      this.depthTextureView = depthTextureView;
      this.textureSize = textureSize;
      this.slotSize = slotSize;
      this.pose = pose;
      this.projection = projection;
      this.projectionBuffer = projectionBuffer;
      this.storage = storage;
      this.dispatcher = dispatcher;
   }

   public boolean enqueue(int x, int y, boolean clear, ItemStackRenderState state) {
      if (!this.bounds.canBatch(state)) {
         this.flush();
         return false;
      }

      if (this.size == 256) {
         this.flush();
      }

      this.states[this.size] = state;
      this.xs[this.size] = x;
      this.ys[this.size] = y;
      this.clears[this.size] = clear;
      this.blockLight[this.size] = state.usesBlockLight();
      this.size++;
      return true;
   }

   public void discard() {
      Arrays.fill(this.states, 0, this.size, null);
      this.size = 0;
   }

   public void flush() {
      if (this.size != 0) {
         GpuTextureView previousColor = RenderSystem.outputColorTextureOverride;
         GpuTextureView previousDepth = RenderSystem.outputDepthTextureOverride;

         try {
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();

            for (int i = 0; i < this.size; i++) {
               if (this.clears[i]) {
                  encoder.clearColorAndDepthTextures(
                     this.texture,
                     GuiRenderer.CLEAR_COLOR,
                     this.depthTexture,
                     0.0,
                     this.xs[i] * this.slotSize,
                     this.textureSize - (this.ys[i] + 1) * this.slotSize,
                     this.slotSize,
                     this.slotSize
                  );
               }
            }

            RenderSystem.outputColorTextureOverride = this.textureView;
            RenderSystem.outputDepthTextureOverride = this.depthTextureView;
            if (!this.projectionReady) {
               this.projection.setupOrtho(-1000.0F, 1000.0F, this.textureSize, this.textureSize, true);
               this.projectionReady = true;
            }

            RenderSystem.setProjectionMatrix(this.projectionBuffer.getBuffer(this.projection), ProjectionType.ORTHOGRAPHIC);
            RenderSystem.enableScissorForRenderTypeDraws(0, 0, this.textureSize, this.textureSize);

            for (int light = 0; light < 2; light++) {
               boolean blocks = light == 1;
               boolean submitted = false;

               for (int i = 0; i < this.size; i++) {
                  if (this.blockLight[i] == blocks) {
                     if (!submitted) {
                        Minecraft.getInstance()
                           .gameRenderer
                           .lighting()
                           .setupFor(blocks ? com.mojang.blaze3d.platform.Lighting.Entry.ITEMS_3D : com.mojang.blaze3d.platform.Lighting.Entry.ITEMS_FLAT);
                        submitted = true;
                     }

                     this.pose.pushPose();

                     try {
                        this.pose.translate(this.xs[i] * this.slotSize + this.slotSize / 2.0F, this.ys[i] * this.slotSize + this.slotSize / 2.0F, 0.0F);
                        this.pose.scale(this.slotSize, -this.slotSize, this.slotSize);
                        this.states[i].submit(this.pose, this.storage, 15728880, OverlayTexture.NO_OVERLAY, 0);
                     } finally {
                        this.pose.popPose();
                     }
                  }
               }

               if (submitted) {
                  this.dispatcher.renderAllFeatures(this.storage);
               }
            }
         } finally {
            RenderSystem.disableScissorForRenderTypeDraws();
            RenderSystem.outputColorTextureOverride = previousColor;
            RenderSystem.outputDepthTextureOverride = previousDepth;
            this.discard();
         }
      }
   }
}
