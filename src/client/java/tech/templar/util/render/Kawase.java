package tech.templar.util.render;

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

public final class Kawase {
   public static final int MAX_ITERATIONS = 8;
   public static final Identifier VSH = Identifier.fromNamespaceAndPath("templar", "core/bagaruki");
   public static final int KAWASE_SIZE = new Std140SizeCalculator().putVec4().get();
   public static final RenderPipeline DOWN = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/bagaruki_kawase_down"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/bagaruki_kawase_down"))
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler0").withUniform("KawaseData", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline UP = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/bagaruki_kawase_up"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/bagaruki_kawase_up"))
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler0").withUniform("KawaseData", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public final GpuTexture[] downTex = new GpuTexture[8];
   public final GpuTextureView[] downView = new GpuTextureView[8];
   public final GpuTexture[] upTex = new GpuTexture[8];
   public final GpuTextureView[] upView = new GpuTextureView[8];
   public final int[] downW = new int[8];
   public final int[] downH = new int[8];
   public final int[] upW = new int[8];
   public final int[] upH = new int[8];
   public GpuTexture finalTex;
   public GpuTextureView finalView;
   public GpuBuffer ubo;
   public int lastW;
   public int lastH;

   public GpuTextureView blur(CommandEncoder enc, GpuBuffer dummy, GpuTextureView source, int width, int height, int iterations, float offset) {
      if (source != null && width > 0 && height > 0) {
         this.ensure(width, height);
         this.ensureUbo();
         int passes = Math.max(1, Math.min(8, iterations));
         float off = Math.max(0.5F, offset);
         GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
         GpuTextureView cur = source;
         int cw = width;
         int ch = height;

         for (int i = 0; i < passes; i++) {
            this.write(enc, cw, ch, off);
            int fi = i;
            GpuTextureView src = cur;
            RenderPass rp = enc.createRenderPass(() -> "templar/bagaruki_kawase_down_" + fi, this.downView[fi], Optional.of(new Vector4f(0.0F)));

            try {
               rp.setPipeline(DOWN);
               rp.bindTexture("Sampler0", src, linear);
               rp.setUniform("KawaseData", this.ubo);
               rp.draw(6, 1, 0, 0);
            } catch (Throwable throwable) {
               if (rp != null) {
                  try {
                     rp.close();
                  } catch (Throwable localThrowable) {
                     throwable.addSuppressed(localThrowable);
                  }
               }

               throw throwable;
            }

            if (rp != null) {
               rp.close();
            }

            cur = this.downView[i];
            cw = this.downW[i];
            ch = this.downH[i];
         }

         for (int i = passes - 1; i >= 0; i--) {
            this.write(enc, cw, ch, off);
            int fi = i;
            GpuTextureView src = cur;
            RenderPass rp = enc.createRenderPass(() -> "templar/bagaruki_kawase_up_" + fi, this.upView[fi], Optional.of(new Vector4f(0.0F)));

            try {
               rp.setPipeline(UP);
               rp.bindTexture("Sampler0", src, linear);
               rp.setUniform("KawaseData", this.ubo);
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

            cur = this.upView[i];
            cw = this.upW[i];
            ch = this.upH[i];
         }

         this.write(enc, cw, ch, off);
         RenderPass rp = enc.createRenderPass(() -> "templar/bagaruki_kawase_final", this.finalView, Optional.of(new Vector4f(0.0F)));

         try {
            rp.setPipeline(UP);
            rp.bindTexture("Sampler0", cur, linear);
            rp.setUniform("KawaseData", this.ubo);
            rp.draw(6, 1, 0, 0);
         } catch (Throwable throwable4) {
            if (rp != null) {
               try {
                  rp.close();
               } catch (Throwable throwable5) {
                  throwable4.addSuppressed(throwable5);
               }
            }

            throw throwable4;
         }

         if (rp != null) {
            rp.close();
         }

         return this.finalView;
      } else {
         return null;
      }
   }

   public void write(CommandEncoder enc, int w, int h, float offset) {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, KAWASE_SIZE).putVec4(w, h, offset, 0.0F).get();
         enc.writeToBuffer(this.ubo.slice(), data);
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
   }

   public void ensureUbo() {
      if (this.ubo == null || this.ubo.isClosed()) {
         this.ubo = RenderSystem.getDevice().createBuffer(() -> "Templar bagaruki kawase", 136, KAWASE_SIZE);
      }
   }

   public void ensure(int width, int height) {
      if (width != this.lastW || height != this.lastH || this.finalTex == null || this.finalTex.isClosed()) {
         this.closeTextures();
         GpuDevice dev = RenderSystem.getDevice();
         this.finalTex = dev.createTexture(() -> "Templar bagaruki kawase final", 12, GpuFormat.RGBA8_UNORM, width, height, 1, 1);
         this.finalView = dev.createTextureView(this.finalTex);
         int cw = width;
         int ch = height;

         for (int i = 0; i < 8; i++) {
            cw = Math.max(1, cw / 2);
            ch = Math.max(1, ch / 2);
            this.downW[i] = this.upW[i] = cw;
            this.downH[i] = this.upH[i] = ch;
            int idx = i;
            int fw = cw;
            int fh = ch;
            this.downTex[i] = dev.createTexture(() -> "Templar bagaruki kawase down " + idx, 12, GpuFormat.RGBA8_UNORM, fw, fh, 1, 1);
            this.downView[i] = dev.createTextureView(this.downTex[i]);
            this.upTex[i] = dev.createTexture(() -> "Templar bagaruki kawase up " + idx, 12, GpuFormat.RGBA8_UNORM, fw, fh, 1, 1);
            this.upView[i] = dev.createTextureView(this.upTex[i]);
         }

         this.lastW = width;
         this.lastH = height;
      }
   }

   public void closeTextures() {
      if (this.finalView != null) {
         this.finalView.close();
         this.finalView = null;
      }

      if (this.finalTex != null) {
         this.finalTex.close();
         this.finalTex = null;
      }

      for (int i = 0; i < 8; i++) {
         if (this.downView[i] != null) {
            this.downView[i].close();
            this.downView[i] = null;
         }

         if (this.downTex[i] != null) {
            this.downTex[i].close();
            this.downTex[i] = null;
         }

         if (this.upView[i] != null) {
            this.upView[i].close();
            this.upView[i] = null;
         }

         if (this.upTex[i] != null) {
            this.upTex[i].close();
            this.upTex[i] = null;
         }
      }

      this.lastW = this.lastH = 0;
   }

   public void close() {
      this.closeTextures();
      if (this.ubo != null) {
         this.ubo.close();
         this.ubo = null;
      }
   }
}
