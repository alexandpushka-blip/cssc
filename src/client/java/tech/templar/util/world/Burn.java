package tech.templar.util.world;
import tech.templar.render.particle.TrailSampler;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class Burn {
   public static final Identifier VSH = Identifier.fromNamespaceAndPath("templar", "core/bagaruki");
   public static final int BURN_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().get();
   public static final RenderPipeline GLOW = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/bagaruki_burn_glow"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/bagaruki_burn_glow"))
         .withBindGroupLayout(
            BindGroupLayout.builder().withSampler("HandSampler").withSampler("MaskSampler").withUniform("BurnData", UniformType.UNIFORM_BUFFER).build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline TRAIL = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/bagaruki_burn_trail"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/bagaruki_burn_trail"))
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withSampler("TrailSampler")
               .withSampler("GlowSampler")
               .withSampler("HandSampler")
               .withSampler("MaskSampler")
               .withUniform("BurnData", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline COMP = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/bagaruki_burn_composite"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/bagaruki_burn_composite"))
         .withBindGroupLayout(
            BindGroupLayout.builder()
               .withSampler("MaskSampler")
               .withSampler("GlowSampler")
               .withSampler("TrailSampler")
               .withUniform("BurnData", UniformType.UNIFORM_BUFFER)
               .build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public GpuTexture glowTex;
   public GpuTexture trailPing;
   public GpuTexture trailPong;
   public GpuTextureView glowView;
   public GpuTextureView trailPingView;
   public GpuTextureView trailPongView;
   public GpuBuffer burnUbo;
   public int lastW;
   public int lastH;
   public boolean pingIsRead = true;

   public void render(
      CommandEncoder enc,
      GpuBuffer dummy,
      GpuTextureView target,
      GpuTextureView handView,
      GpuTextureView maskView,
      int width,
      int height,
      float time,
      float strength,
      float radiusPx,
      float flameSpeed,
      float heightPx,
      float flowSpeed,
      float trailStrength,
      float decay,
      boolean fillMode,
      float colorMix,
      int fireArgb,
      float glowStrength
   ) {
      if (!(strength <= 0.001F) || !(trailStrength <= 0.001F)) {
         this.ensure(width, height);
         this.ensureUbo();
         GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
         float fr = (fireArgb >> 16 & 0xFF) / 255.0F;
         float fg = (fireArgb >> 8 & 0xFF) / 255.0F;
         float fb = (fireArgb & 0xFF) / 255.0F;
         MemoryStack stack = MemoryStack.stackPush();

         try {
            ByteBuffer data = Std140Builder.onStack(stack, BURN_SIZE)
               .putVec4(width, height, time, fillMode ? 1.0F : 0.0F)
               .putVec4(Math.max(2.0F, radiusPx), Math.max(0.0F, strength), Math.max(0.05F, flameSpeed), clamp01(colorMix))
               .putVec4(clamp(decay, 0.85F, 0.995F), Math.max(4.0F, heightPx), Math.max(0.05F, flowSpeed), Math.max(0.0F, trailStrength))
               .putVec4(fr, fg, fb, Math.max(0.05F, glowStrength))
               .get();
            enc.writeToBuffer(this.burnUbo.slice(), data);
         } catch (Throwable throwable) {
            if (stack != null) {
               try {
                  stack.close();
               } catch (Throwable localThrowable) {
                  throwable.addSuppressed(localThrowable);
               }
            }

            throw throwable;
         }

         if (stack != null) {
            stack.close();
         }

         RenderPass rp = enc.createRenderPass(() -> "templar/bagaruki_burn_glow", this.glowView, Optional.of(new Vector4f(0.0F)));

         try {
            rp.setPipeline(GLOW);
            rp.bindTexture("HandSampler", handView, linear);
            rp.bindTexture("MaskSampler", maskView, linear);
            rp.setUniform("BurnData", this.burnUbo);
            rp.draw(6, 1, 0, 0);
         } catch (Throwable throwable2) {
            if (rp != null) {
               try {
                  rp.close();
               } catch (Throwable throwable3) {
                  throwable2.addSuppressed(throwable3);
               }
            }

            throw throwable2;
         }

         if (rp != null) {
            rp.close();
         }

         GpuTextureView trailView = this.glowView;
         if (trailStrength > 0.001F) {
            GpuTextureView prev = this.pingIsRead ? this.trailPingView : this.trailPongView;
            GpuTextureView next = this.pingIsRead ? this.trailPongView : this.trailPingView;
            RenderPass rpx = enc.createRenderPass(() -> "templar/bagaruki_burn_trail", next, Optional.of(new Vector4f(0.0F)));

            try {
               rpx.setPipeline(TRAIL);
               rpx.bindTexture("TrailSampler", prev, linear);
               rpx.bindTexture("GlowSampler", this.glowView, linear);
               rpx.bindTexture("HandSampler", handView, linear);
               rpx.bindTexture("MaskSampler", maskView, linear);
               rpx.setUniform("BurnData", this.burnUbo);
               rpx.draw(6, 1, 0, 0);
            } catch (Throwable throwable4) {
               if (rpx != null) {
                  try {
                     rpx.close();
                  } catch (Throwable throwable5) {
                     throwable4.addSuppressed(throwable5);
                  }
               }

               throw throwable4;
            }

            if (rpx != null) {
               rpx.close();
            }

            trailView = next;
            this.pingIsRead = !this.pingIsRead;
         }

         RenderPass rpx = enc.createRenderPass(() -> "templar/bagaruki_burn_composite", target, Optional.empty());

         try {
            rpx.setPipeline(COMP);
            rpx.bindTexture("MaskSampler", maskView, linear);
            rpx.bindTexture("GlowSampler", this.glowView, linear);
            rpx.bindTexture("TrailSampler", trailView, linear);
            rpx.setUniform("BurnData", this.burnUbo);
            rpx.draw(6, 1, 0, 0);
         } catch (Throwable throwable6) {
            if (rpx != null) {
               try {
                  rpx.close();
               } catch (Throwable throwable7) {
                  throwable6.addSuppressed(throwable7);
               }
            }

            throw throwable6;
         }

         if (rpx != null) {
            rpx.close();
         }
      }
   }

   public static float clamp01(float v) {
      return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
   }

   public static float clamp(float v, float lo, float hi) {
      return v < lo ? lo : Math.min(v, hi);
   }

   public void ensureUbo() {
      if (this.burnUbo == null || this.burnUbo.isClosed()) {
         this.burnUbo = RenderSystem.getDevice().createBuffer(() -> "Templar bagaruki burn data", 136, BURN_SIZE);
      }
   }

   public void ensure(int width, int height) {
      if (width != this.lastW || height != this.lastH || this.glowTex == null || this.glowTex.isClosed()) {
         this.closeTextures();
         GpuDevice dev = RenderSystem.getDevice();
         int usage = 13;
         int effectW = Math.max(1, (width + 1) / 2);
         int effectH = Math.max(1, (height + 1) / 2);
         this.glowTex = dev.createTexture(() -> "Templar bagaruki burn glow", usage, GpuFormat.RGBA8_UNORM, effectW, effectH, 1, 1);
         this.trailPing = dev.createTexture(() -> "Templar bagaruki burn trail ping", usage, GpuFormat.RGBA8_UNORM, effectW, effectH, 1, 1);
         this.trailPong = dev.createTexture(() -> "Templar bagaruki burn trail pong", usage, GpuFormat.RGBA8_UNORM, effectW, effectH, 1, 1);
         this.glowView = dev.createTextureView(this.glowTex);
         this.trailPingView = dev.createTextureView(this.trailPing);
         this.trailPongView = dev.createTextureView(this.trailPong);
         this.lastW = width;
         this.lastH = height;
         this.pingIsRead = true;
         CommandEncoder enc = RenderSystem.getDevice().createCommandEncoder();
         enc.clearColorTexture(this.trailPing, new Vector4f(0.0F));
         enc.clearColorTexture(this.trailPong, new Vector4f(0.0F));
         enc.clearColorTexture(this.glowTex, new Vector4f(0.0F));
      }
   }

   public void closeTextures() {
      if (this.glowView != null) {
         this.glowView.close();
         this.glowView = null;
      }

      if (this.glowTex != null) {
         this.glowTex.close();
         this.glowTex = null;
      }

      if (this.trailPingView != null) {
         this.trailPingView.close();
         this.trailPingView = null;
      }

      if (this.trailPing != null) {
         this.trailPing.close();
         this.trailPing = null;
      }

      if (this.trailPongView != null) {
         this.trailPongView.close();
         this.trailPongView = null;
      }

      if (this.trailPong != null) {
         this.trailPong.close();
         this.trailPong = null;
      }

      this.lastW = this.lastH = 0;
   }

   public void close() {
      this.closeTextures();
      if (this.burnUbo != null) {
         this.burnUbo.close();
         this.burnUbo = null;
      }
   }
}
