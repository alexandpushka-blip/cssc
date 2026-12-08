package tech.templar.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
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
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;

public final class MarkerRenderer {
   public static final int MAX_MARKERS = 24;
   public static final int UBO_SIZE = 784;
   public static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/hit_vortex"))
         .withVertexShader(Identifier.fromNamespaceAndPath("templar", "core/hit_vortex"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/hit_vortex"))
         .withBindGroupLayout(BindGroupLayout.builder().withUniform("HitVortexData", UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );
   public static GpuBuffer ubo;
   public static GpuBuffer dummyVertexBuffer;
   public static ByteBuffer staging;
   public static boolean broken;

   public static void render(int count, float[] markers, float[] colors) {
      if (!broken && count > 0) {
         count = Math.min(count, 24);

         try {
            RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            if (main == null || main.getColorTextureView() == null) {
               return;
            }

            if (staging == null) {
               staging = MemoryUtil.memAlloc(784);
            }

            staging.clear();
            staging.putFloat(main.width).putFloat(main.height).putFloat(0.0F).putFloat(count);

            for (int i = 0; i < 24; i++) {
               int base = i * 4;
               if (i < count) {
                  staging.putFloat(markers[base]).putFloat(markers[base + 1]).putFloat(markers[base + 2]).putFloat(markers[base + 3]);
               } else {
                  staging.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
               }
            }

            for (int i = 0; i < 24; i++) {
               int base = i * 4;
               if (i < count) {
                  staging.putFloat(colors[base]).putFloat(colors[base + 1]).putFloat(colors[base + 2]).putFloat(colors[base + 3]);
               } else {
                  staging.putFloat(0.0F).putFloat(0.0F).putFloat(0.0F).putFloat(0.0F);
               }
            }

            staging.flip();
            if (ubo == null || ubo.isClosed()) {
               ubo = RenderSystem.getDevice().createBuffer(() -> "Templar hit vortex ubo", 136, 784L);
            }

            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            encoder.writeToBuffer(ubo.slice(0L, staging.remaining()), staging);
            RenderPass pass = encoder.createRenderPass(() -> "templar/hit_vortex", main.getColorTextureView(), Optional.empty());

            try {
               pass.setPipeline(PIPELINE);
               pass.setUniform("HitVortexData", ubo.slice(0L, 784L));
               pass.draw(count * 6, 1, 0, 0);
            } catch (Throwable throwable) {
               if (pass != null) {
                  try {
                     pass.close();
                  } catch (Throwable localThrowable) {
                     throwable.addSuppressed(localThrowable);
                  }
               }

               throw throwable;
            }

            if (pass != null) {
               pass.close();
            }
         } catch (Throwable t) {
            broken = true;
            t.printStackTrace();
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
         dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar hit vortex dummy vertex", 32, data);
      } finally {
         MemoryUtil.memFree(data);
      }

      return dummyVertexBuffer;
   }
}
