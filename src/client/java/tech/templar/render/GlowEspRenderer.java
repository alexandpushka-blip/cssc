package tech.templar.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class GlowEspRenderer {
   public static final int MAX_MIPS = 5;
   public static final Identifier VSH = Identifier.fromNamespaceAndPath("templar", "core/bagaesp_glow");
   public static final Identifier DOWN_FSH = Identifier.fromNamespaceAndPath("templar", "core/bagaesp_down");
   public static final Identifier UP_FSH = Identifier.fromNamespaceAndPath("templar", "core/bagaesp_up");
   public static final Identifier COMBINE_FSH = Identifier.fromNamespaceAndPath("templar", "core/bagaesp_combine");
   public static final int KAWASE_SIZE = new Std140SizeCalculator().putVec4().get();
   public static final int ESP_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().putVec4().putVec4().putVec4().get();
   public static final RenderPipeline DOWN_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/bagaesp_down"))
         .withVertexShader(VSH)
         .withFragmentShader(DOWN_FSH)
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler0").withUniform("EspKawaseData", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline UP_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/bagaesp_up"))
         .withVertexShader(VSH)
         .withFragmentShader(UP_FSH)
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler0").withUniform("EspKawaseData", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final RenderPipeline COMBINE_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/bagaesp_combine"))
         .withVertexShader(VSH)
         .withFragmentShader(COMBINE_FSH)
         .withBindGroupLayout(
            BindGroupLayout.builder().withSampler("maskTexture").withSampler("glowTexture").withUniform("EspData", UniformType.UNIFORM_BUFFER).build()
         )
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static final GpuTexture[] mipTextures = new GpuTexture[5];
   public static final GpuTextureView[] mipViews = new GpuTextureView[5];
   public static final int[] mipWidths = new int[5];
   public static final int[] mipHeights = new int[5];
   public static GpuTexture maskTexture;
   public static GpuTextureView maskView;
   public static boolean maskValid;
   public static GpuBuffer kawaseBuffer;
   public static GpuBuffer espBuffer;
   public static GpuBuffer dummyVertexBuffer;
   public static int lastW;
   public static int lastH;
   public static boolean disabled;

   public static boolean captureMask() {
      RenderTarget outline = Minecraft.getInstance().levelRenderer.entityOutlineTarget();
      if (outline != null && outline.width != 0 && outline.height != 0 && outline.getColorTexture() != null) {
         try {
            ensureMask(outline.width, outline.height);
            RenderSystem.getDevice()
               .createCommandEncoder()
               .copyTextureToTexture(outline.getColorTexture(), maskTexture, 0, 0, 0, 0, 0, outline.width, outline.height);
            maskValid = true;
            disabled = false;
            return true;
         } catch (Throwable t) {
            maskValid = false;
            t.printStackTrace();
            return false;
         }
      } else {
         maskValid = false;
         return false;
      }
   }

   public static void reset() {
      cleanupMips();
      if (maskView != null) {
         maskView.close();
         maskView = null;
      }

      if (maskTexture != null) {
         maskTexture.close();
         maskTexture = null;
      }

      maskValid = false;
      disabled = false;
      lastH = 0;
      lastW = 0;
   }

   /** @deprecated */
   public static void invalidate() {
      reset();
   }

   public static void render(ColorConfig p) {
      if (maskValid && maskView != null && maskTexture != null && !maskTexture.isClosed()) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget main = mc.gameRenderer.mainRenderTarget();
         if (main != null && main.getColorTextureView() != null) {
            int width = maskTexture.getWidth(0);
            int height = maskTexture.getHeight(0);
            if (width > 0 && height > 0) {
               try {
                  ensureMips(width, height);
                  ensureBuffers();
                  float radius = clamp(p.glowRadius, 0.0F, 1.0F);
                  int levels = Math.max(1, Math.min(5, 1 + Math.round(radius * 4.0F)));
                  float upOffset = 0.5F + radius * 3.5F;
                  CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
                  GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                  GpuTextureView current = maskView;
                  int inputW = width;
                  int inputH = height;

                  for (int i = 0; i < levels; i++) {
                     writeKawase(encoder, 0.5F / inputW, 0.5F / inputH, 1.0F);
                     int fi = i;
                     GpuTextureView src = current;
                     RenderPass rp = encoder.createRenderPass(() -> "templar/bagaesp_down_" + fi, mipViews[fi], Optional.of(new Vector4f(0.0F)));

                     try {
                        rp.setPipeline(DOWN_PIPELINE);
                        rp.bindTexture("Sampler0", src, linear);
                        rp.setUniform("EspKawaseData", kawaseBuffer);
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

                     current = mipViews[i];
                     inputW = mipWidths[i];
                     inputH = mipHeights[i];
                  }

                  for (int i = levels - 1; i > 0; i--) {
                     writeKawase(encoder, 0.5F / mipWidths[i], 0.5F / mipHeights[i], upOffset);
                     int fi = i;
                     RenderPass rp = encoder.createRenderPass(() -> "templar/bagaesp_up_" + (fi - 1), mipViews[fi - 1], Optional.of(new Vector4f(0.0F)));

                     try {
                        rp.setPipeline(UP_PIPELINE);
                        rp.bindTexture("Sampler0", mipViews[fi], linear);
                        rp.setUniform("EspKawaseData", kawaseBuffer);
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
                  }

                  writeEsp(encoder, width, height, p);
                  RenderPass rp = encoder.createRenderPass(() -> "templar/bagaesp_combine", main.getColorTextureView(), Optional.empty());

                  try {
                     rp.setPipeline(COMBINE_PIPELINE);
                     rp.bindTexture("maskTexture", maskView, linear);
                     rp.bindTexture("glowTexture", mipViews[0], linear);
                     rp.setUniform("EspData", espBuffer);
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

                  disabled = false;
               } catch (Throwable t) {
                  t.printStackTrace();
               }
            }
         }
      }
   }

   public static void ensureMask(int w, int h) {
      if (maskTexture == null || maskTexture.isClosed() || maskTexture.getWidth(0) != w || maskTexture.getHeight(0) != h) {
         if (maskView != null) {
            maskView.close();
         }

         if (maskTexture != null) {
            maskTexture.close();
         }

         maskTexture = RenderSystem.getDevice().createTexture(() -> "Templar bagaesp mask", 5, GpuFormat.RGBA8_UNORM, w, h, 1, 1);
         maskView = RenderSystem.getDevice().createTextureView(maskTexture);
         maskValid = false;
      }
   }

   public static void ensureMips(int width, int height) {
      if (width != lastW || height != lastH || mipTextures[0] == null || mipTextures[0].isClosed()) {
         cleanupMips();
         int w = width;
         int h = height;

         for (int i = 0; i < 5; i++) {
            w = Math.max(1, w / 2);
            h = Math.max(1, h / 2);
            mipWidths[i] = w;
            mipHeights[i] = h;
            int idx = i;
            int fw = w;
            int fh = h;
            mipTextures[i] = RenderSystem.getDevice().createTexture(() -> "Templar bagaesp mip " + idx, 12, GpuFormat.RGBA8_UNORM, fw, fh, 1, 1);
            mipViews[i] = RenderSystem.getDevice().createTextureView(mipTextures[i]);
         }

         lastW = width;
         lastH = height;
      }
   }

   public static void cleanupMips() {
      for (int i = 0; i < 5; i++) {
         if (mipViews[i] != null) {
            mipViews[i].close();
            mipViews[i] = null;
         }

         if (mipTextures[i] != null) {
            mipTextures[i].close();
            mipTextures[i] = null;
         }
      }
   }

   public static void ensureBuffers() {
      if (kawaseBuffer == null || kawaseBuffer.isClosed()) {
         kawaseBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar bagaesp kawase", 136, KAWASE_SIZE);
      }

      if (espBuffer == null || espBuffer.isClosed()) {
         espBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar bagaesp data", 136, ESP_SIZE);
      }
   }

   public static void writeKawase(CommandEncoder encoder, float halfX, float halfY, float offset) {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         ByteBuffer data = Std140Builder.onStack(stack, KAWASE_SIZE).putVec4(halfX, halfY, offset, 0.0F).get();
         encoder.writeToBuffer(kawaseBuffer.slice(), data);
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

   public static void writeEsp(CommandEncoder encoder, int width, int height, ColorConfig p) {
      MemoryStack stack = MemoryStack.stackPush();

      try {
         float cr = (p.color >> 16 & 0xFF) / 255.0F;
         float cg = (p.color >> 8 & 0xFF) / 255.0F;
         float cb = (p.color & 0xFF) / 255.0F;
         float fr = (p.friendColor >> 16 & 0xFF) / 255.0F;
         float fg = (p.friendColor >> 8 & 0xFF) / 255.0F;
         float fb = (p.friendColor & 0xFF) / 255.0F;
         ByteBuffer data = Std140Builder.onStack(stack, ESP_SIZE)
            .putVec4(cr, cg, cb, clamp(p.opacity, 0.0F, 1.0F))
            .putVec4(fr, fg, fb, p.friendEnabled ? 1.0F : 0.0F)
            .putVec4(1.0F / width, 1.0F / height, Math.max(0, Math.min(5, p.outlineWidth)), p.outlineMode)
            .putVec4(Math.max(0.0F, p.glowStrength), Math.max(0.05F, p.glowFalloff), Math.max(0.0F, p.fillOpacity), Math.max(0.0F, p.innerGlow))
            .putVec4(Math.max(0.0F, p.outlineStrength), clamp(p.outlineWhite, 0.0F, 1.0F), p.glowEnabled ? 1.0F : 0.0F, p.fillEnabled ? 1.0F : 0.0F)
            .putVec4(phase(p.shimmerPeriodSec), p.shimmerEnabled ? 1.0F : 0.0F, Math.max(0.005F, p.shimmerWidth), Math.max(0.0F, p.shimmerBrightness))
            .putVec4(
               p.pulseEnabled ? clamp(p.pulseAmount, 0.0F, 1.0F) : 0.0F,
               phase(1.0F / Math.max(0.05F, p.pulseSpeed)),
               Math.max(0.0F, p.saturation),
               p.outlineEnabled ? 1.0F : 0.0F
            )
            .get();
         encoder.writeToBuffer(espBuffer.slice(), data);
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

   public static float phase(float periodSec) {
      long periodMs = Math.max(1L, (long)(periodSec * 1000.0F));
      return (float)(System.currentTimeMillis() % periodMs) / (float)periodMs;
   }

   public static float clamp(float v, float min, float max) {
      return v < min ? min : Math.min(v, max);
   }

   public static GpuBuffer dummyVertexBuffer() {
      if (dummyVertexBuffer != null && !dummyVertexBuffer.isClosed()) {
         return dummyVertexBuffer;
      }

      ByteBuffer data = MemoryUtil.memAlloc(4);
      data.putInt(0).flip();

      try {
         dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar bagaesp dummy vertex", 32, data);
      } finally {
         MemoryUtil.memFree(data);
      }

      return dummyVertexBuffer;
   }
}
