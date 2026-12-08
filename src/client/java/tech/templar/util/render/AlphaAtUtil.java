package tech.templar.util.render;
import tech.templar.ui.Window;
import tech.templar.world.TargetUtil;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.buffers.GpuBufferSlice.MappedView;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class AlphaAtUtil {
   public static final Identifier VSH = Identifier.fromNamespaceAndPath("templar", "core/shader_hands");
   public static final int PICK_SIZE = new Std140SizeCalculator().putVec4().putVec4().putVec4().putVec4().get();
   public static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/hand_pick"))
         .withVertexShader(VSH)
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/hand_pick"))
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("HandsSampler").withUniform("PickData", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(
            new ColorTargetState(Optional.of(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE)), GpuFormat.RGBA8_UNORM, 7)
         )
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static GpuBuffer pickParams;
   public static GpuBuffer readback;
   public static GpuBuffer dummyVertexBuffer;
   public static boolean disabled;

   public static float alphaAt(double px, double py) {
      if (disabled) {
         return 0.0F;
      }

      TextureTarget hands = TargetUtil.target();
      if (hands != null && hands.width > 0) {
         com.mojang.blaze3d.platform.Window window = Minecraft.getInstance().getWindow();
         double scaleX = (double)hands.width / Math.max(1, window.getScreenWidth());
         double scaleY = (double)hands.height / Math.max(1, window.getScreenHeight());
         int x = Mth.clamp((int)(px * scaleX), 0, hands.width - 1);
         int y = Mth.clamp(hands.height - 1 - (int)(py * scaleY), 0, hands.height - 1);

         try {
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            if (readback == null || readback.isClosed()) {
               readback = RenderSystem.getDevice().createBuffer(() -> "Templar hand pick readback", 9, 256L);
            }

            encoder.copyTextureToBuffer(hands.getColorTexture(), readback, 0L, () -> {}, 0, x, y, 1, 1);
            MappedView view = readback.map(true, false);

            float value;
            try {
               ByteBuffer data = view.data();
               value = (data.get(3) & 0xFF) / 255.0F;
            } catch (Throwable throwable) {
               if (view != null) {
                  try {
                     view.close();
                  } catch (Throwable localThrowable) {
                     throwable.addSuppressed(localThrowable);
                  }
               }

               throw throwable;
            }

            if (view != null) {
               view.close();
            }

            return value;
         } catch (Throwable t) {
            disabled = true;
            t.printStackTrace();
            return 0.0F;
         }
      } else {
         return 0.0F;
      }
   }

   public static void highlight(float minU, float maxU, float r, float g, float b, float outline, float fill) {
      highlightInternal(minU, maxU, r, g, b, outline, fill, 1.6F, false, false, 0.0F);
   }

   public static void highlightKill(float r, float g, float b, float outline, float fill, boolean sand, float disappearanceProgress) {
      highlightInternal(0.0F, 1.0F, r, g, b, outline, fill, 2.15F, true, sand, disappearanceProgress);
   }

   public static void highlightInternal(
      float minU,
      float maxU,
      float r,
      float g,
      float b,
      float outline,
      float fill,
      float thickness,
      boolean killStyle,
      boolean sand,
      float disappearanceProgress
   ) {
      if (!disabled && (!(outline <= 0.01F) || !(fill <= 0.01F))) {
         TextureTarget hands = TargetUtil.target();
         RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
         if (hands != null && main != null && main.getColorTextureView() != null) {
            try {
               if (pickParams == null || pickParams.isClosed()) {
                  pickParams = RenderSystem.getDevice().createBuffer(() -> "Templar hand pick params", 136, PICK_SIZE);
               }

               MemoryStack stack = MemoryStack.stackPush();

               try {
                  Std140Builder bld = Std140Builder.onStack(stack, PICK_SIZE)
                     .putVec4(r, g, b, outline)
                     .putVec4(fill, thickness / hands.width, thickness / hands.height, (float)hands.width / Math.max(1, hands.height))
                     .putVec4(minU, maxU, killStyle ? 1.0F : 0.0F, (float)(System.currentTimeMillis() % 100000L) / 1000.0F)
                     .putVec4(Math.clamp(disappearanceProgress, 0.0F, 1.0F), sand ? 1.0F : 0.0F, hands.width, hands.height);
                  RenderSystem.getDevice().createCommandEncoder().writeToBuffer(pickParams.slice(), bld.get());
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

               GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
               RenderPass pass = RenderSystem.getDevice()
                  .createCommandEncoder()
                  .createRenderPass(() -> "templar/hand_pick", main.getColorTextureView(), Optional.empty());

               try {
                  pass.setPipeline(PIPELINE);
                  pass.setUniform("PickData", pickParams);
                  pass.bindTexture("HandsSampler", hands.getColorTextureView(), linear);
                  pass.draw(6, 1, 0, 0);
               } catch (Throwable throwable2) {
                  if (pass != null) {
                     try {
                        pass.close();
                     } catch (Throwable throwable3) {
                        throwable2.addSuppressed(throwable3);
                     }
                  }

                  throw throwable2;
               }

               if (pass != null) {
                  pass.close();
               }
            } catch (Throwable t) {
               disabled = true;
               t.printStackTrace();
            }
         }
      }
   }

   public static GpuBuffer dummyVertexBuffer() {
      if (dummyVertexBuffer != null && !dummyVertexBuffer.isClosed()) {
         return dummyVertexBuffer;
      }

      ByteBuffer data = MemoryUtil.memAlloc(4);
      data.putInt(0).flip();

      try {
         dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar hand pick dummy vertex", 32, data);
      } finally {
         MemoryUtil.memFree(data);
      }

      return dummyVertexBuffer;
   }
}
