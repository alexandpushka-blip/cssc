package tech.templar.render;
import tech.templar.render.core.Color;
import tech.templar.render.core.Mesh;
import tech.templar.render.core.VertexFormat;
import tech.templar.util.render.CrmRuntime;
import tech.templar.util.render.FramebufferResizer;
import tech.templar.util.render.HasFramebuffer;
import tech.templar.util.math.PyramidPlan;
import tech.templar.util.math.Region;
import tech.templar.util.render.Passe;
import tech.templar.world.DimensionUtil;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.buffer.framebuffer.Framebuffer;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferImpl;
import com.ferra13671.cometrenderer.buffer.framebuffer.FramebufferInfo;
import com.ferra13671.cometrenderer.glsl.uniform.UniformType;
import com.ferra13671.cometrenderer.glsl.uniform.uniforms.Vec2GlUniform;
import com.ferra13671.cometrenderer.glsl.GlProgram;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.ferra13671.cometrenderer.scissor.ScissorRect;
import com.ferra13671.cometrenderer.scissor.ScissorStack;
import com.ferra13671.cometrenderer.vertex.DrawMode;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import lombok.Generated;
import org.joml.Vector2f;

public class BlurProvider implements HasFramebuffer {
   public static final long HUD_MIN_UPDATE_INTERVAL_NS = 6060606L;
   public BlurConfig blurConfig;
   public final FramebufferImpl blurFrameBuffer = new FramebufferImpl(
      FramebufferInfo.builder().name("Blur framebuffer").useDepth(false).clearColor(new java.awt.Color(0, 0, 0, 0)).width(1).height(1).build()
   );
   public final FramebufferImpl blurFrameBufferInternal1 = new FramebufferImpl(
      FramebufferInfo.builder().name("Blur framebuffer internal 1").useDepth(false).clearColor(new java.awt.Color(0, 0, 0, 0)).width(1).height(1).build()
   );
   public final FramebufferImpl blurFrameBufferInternal2 = new FramebufferImpl(
      FramebufferInfo.builder().name("Blur framebuffer internal 2").useDepth(false).clearColor(new java.awt.Color(0, 0, 0, 0)).width(1).height(1).build()
   );
   public final Vector2f texelSize = new Vector2f();
   public com.ferra13671.cometrenderer.vertex.mesh.Mesh fullscreenQuad;
   public int quadWidth;
   public int quadHeight;
   public boolean usedThisFrame;
   public boolean usedLastFrame;
   public boolean preparedThisFrame;
   public boolean holdStatic;
   public final List<Region> requestedRegions = new ArrayList<>();
   public List<Region> lastPreparedRegions = List.of();
   public BlurConfig lastPreparedConfig;
   public int lastPreparedWidth = -1;
   public int lastPreparedHeight = -1;
   public long lastPreparedNanos;
   public final boolean hudPyramid;
   public boolean pyramidFailed;
   public int pyramidTexture;
   public List<PyramidPlan> pyramidPlan = List.of();

   public BlurProvider(BlurConfig blurConfig) {
      this(blurConfig, false);
   }

   public BlurProvider(BlurConfig blurConfig, boolean hudPyramid) {
      this.blurConfig = blurConfig;
      this.hudPyramid = hudPyramid;
   }

   public int getColorTextureId() {
      return this.pyramidTexture != 0 ? this.pyramidTexture : this.blurFrameBuffer.getColorTextureId();
   }

   public boolean isDownsampled() {
      return this.pyramidTexture != 0;
   }

   @Override
   public Framebuffer getFramebuffer() {
      return this.blurFrameBuffer;
   }

   public void beginFrame() {
      if (!this.usedThisFrame) {
         this.lastPreparedNanos = 0L;
         this.holdStatic = false;
      }

      this.usedLastFrame = this.usedThisFrame;
      this.usedThisFrame = false;
      this.preparedThisFrame = false;
      this.requestedRegions.clear();
   }

   public void requestRegion(float x, float y, float width, float height) {
      if (Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(width) && Float.isFinite(height) && !(width <= 0.0F) && !(height <= 0.0F)) {
         this.requestedRegions.add(new Region((int)Math.floor(x), (int)Math.floor(y), (int)Math.ceil(x + width), (int)Math.ceil(y + height)));
      }
   }

   public void prepareIfUsedLastFrame() {
      if (this.usedLastFrame && !this.preparedThisFrame) {
         this.blurFrame();
      }
   }

   public void ensurePrepared() {
      this.usedThisFrame = true;
      if (!this.preparedThisFrame) {
         this.blurFrame();
      }
   }

   public void setHoldStatic(boolean hold) {
      this.holdStatic = hold;
   }

   public void blurFrame() {
      try (var profile = UiProfiler.sample(UiProfiler.Stage.BLUR)) {
         this.blurProfiledFrame();
      }
   }

   private void blurProfiledFrame() {
      // Finish queued UI draws before touching a texture they may still sample.
      CrmRuntime.flushHudDraws();
      ScissorStack scissors = CometRenderer.getScissorStack();
      ArrayList<ScissorRect> saved = new ArrayList<>(scissors);
      GlProgram program = CometRenderer.getCurrentProgram();
      int framebuffer = CrmRuntime.framebuffer;
      boolean blending = CrmRuntime.blend;
      BlendFunction blend = CrmRuntime.blendFunction;
      Map<Integer, Integer> samplers = new HashMap<>(CrmRuntime.boundSamplers);
      CometRenderer.getShaderColor().push();
      CometRenderer.getShaderColor().resetColor();
      scissors.clear();

      try {
         RenderBootstrap.clearSamplers();
         // A convolution replaces its destination; inheriting additive/entity blending corrupts it.
         CometRenderer.disableBlend();
         this.blurFrameUnclipped();
      } finally {
         try {
            CrmRuntime.flushHudDraws();
         } finally {
            CrmRuntime.bindFramebuffer(framebuffer);
            CrmRuntime.blending(blending);
            CrmRuntime.blendFunction = blend;
            CrmRuntime.boundSamplers.clear();
            CrmRuntime.boundSamplers.putAll(samplers);
            CometRenderer.setCurrentProgram(program);
            CometRenderer.getShaderColor().pop();
            scissors.clear();
            scissors.addAll(saved);
         }
      }
   }

   public void blurFrameUnclipped() {
      Framebuffer input = RenderBootstrap.getMainFramebuffer();
      Framebuffer output = this.blurFrameBufferInternal1;
      float width = input.getWidth();
      float height = input.getHeight();
      long now = System.nanoTime();
      boolean sameLayout = this.lastPreparedConfig == this.blurConfig
         && this.lastPreparedWidth == (int)width
         && this.lastPreparedHeight == (int)height;
      boolean staticReuse = this.holdStatic && this.lastPreparedNanos != 0L && sameLayout;
      boolean recentReuse = !this.requestedRegions.isEmpty()
         && sameLayout
         && now - this.lastPreparedNanos >= 0L
         && now - this.lastPreparedNanos < 6060606L;
      if (staticReuse || recentReuse) {
         RenderBootstrap.getMainFramebuffer().bind(false);
         this.preparedThisFrame = true;
      } else {
         if (this.hudPyramid
            && !this.pyramidFailed
             && CrmRuntime.active()
             && FontGenerationUtil.ENABLED
             && this.blurConfig == BlurConfig.DEFAULT) {
            try {
               if (!sameLayout || this.pyramidPlan.isEmpty()) {
                  // Later HUD batches can request new rectangles in this same frame.
                  // Populate the whole reduced texture so none can sample an unwritten strip.
                  this.pyramidPlan = DimensionUtil.create((int)width, (int)height,
                     List.of(new Region(0, 0, (int)width, (int)height)));
               }

               this.pyramidTexture = BloomRenderer.render(CrmRuntime.resources().texture(input.getColorTextureId()), this.pyramidPlan, (int)width, (int)height);
               this.recordPrepared((int)width, (int)height);
               this.preparedThisFrame = true;
               return;
            } catch (RuntimeException failure) {
               this.pyramidFailed = true;
               CometRenderer.getLogger().warn("HUD pyramid blur unavailable: " + failure);
            }
         }

         this.pyramidTexture = 0;
         FramebufferResizer.resizeToParent(this.blurFrameBuffer, input);
         FramebufferResizer.resizeToParent(this.blurFrameBufferInternal1, input);
         FramebufferResizer.resizeToParent(this.blurFrameBufferInternal2, input);
         com.ferra13671.cometrenderer.vertex.mesh.Mesh mesh = this.fullscreenQuad((int)width, (int)height);
         CometRenderer.setCurrentProgram(RenderBootstrap.getPrograms().BLUR_FRAME);
         CometRenderer.applyShaderColorUniform();
         RenderBootstrap.applyMatrixUniform();
         ((Vec2GlUniform)CometRenderer.getCurrentProgram().getUniform("texelSize", UniformType.VEC2)).set(this.texelSize.set(1.0F / width, 1.0F / height));

          Passe[] passes = this.hudPyramid ? BlurConfig.HUD_FALLBACK.passes : this.blurConfig.passes;
          for (int i = 0; i < passes.length; i++) {
             if (i == passes.length - 1) {
                output = this.blurFrameBuffer;
             }

              passes[i].draw(input, output, mesh);
            input = output;
            output = i % 2 == 0 ? this.blurFrameBufferInternal2 : this.blurFrameBufferInternal1;
         }

         RenderBootstrap.getMainFramebuffer().bind(false);
         if (!this.requestedRegions.isEmpty() || this.holdStatic) {
            this.recordPrepared((int)width, (int)height);
         }

         this.preparedThisFrame = true;
      }
   }

   public void recordPrepared(int width, int height) {
      this.lastPreparedRegions = List.copyOf(this.requestedRegions);
      this.lastPreparedConfig = this.blurConfig;
      this.lastPreparedWidth = width;
      this.lastPreparedHeight = height;
      this.lastPreparedNanos = System.nanoTime();
   }

   public com.ferra13671.cometrenderer.vertex.mesh.Mesh fullscreenQuad(int width, int height) {
      if (this.fullscreenQuad != null && this.quadWidth == width && this.quadHeight == height) {
         return this.fullscreenQuad;
      }

      if (this.fullscreenQuad != null) {
         this.fullscreenQuad.close();
      }

      this.fullscreenQuad = com.ferra13671.cometrenderer.vertex.mesh.Mesh.builder(
            DrawMode.QUADS, com.ferra13671.cometrenderer.vertex.format.VertexFormat.POSITION
         )
         .vertex(-1.0F, -1.0F, 0.0F)
         .vertex(-1.0F, 1.0F, 0.0F)
         .vertex(1.0F, 1.0F, 0.0F)
         .vertex(1.0F, -1.0F, 0.0F)
         .buildNullable();
      this.quadWidth = width;
      this.quadHeight = height;
      return this.fullscreenQuad;
   }

   @Generated
   public BlurConfig getBlurConfig() {
      return this.blurConfig;
   }

   @Generated
   public void setBlurConfig(BlurConfig blurConfig) {
      this.blurConfig = blurConfig;
   }
}
