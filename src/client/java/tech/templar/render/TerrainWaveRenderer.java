package tech.templar.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryStack;
import tech.templar.base.mixins.IRenderPipelines;
import tech.templar.features.module.visuals.CustomWorld;

public final class TerrainWaveRenderer {
   public static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/terrain_wave");
   public static final int UNIFORM_SIZE = new Std140SizeCalculator().putVec4().get();
   public static RenderPipeline solidPipeline;
   public static RenderPipeline cutoutPipeline;
   public static GpuBuffer uniformBuffer;
   public static boolean active;
   public static boolean disabled;
   public static long lastNanos;
   public static double phase;

   public static void beginFrame() {
      if (!disabled && CustomWorld.windActive()) {
         try {
            init();
            long now = System.nanoTime();
            float dt = lastNanos == 0L ? 0.016F : Math.min((float)(now - lastNanos) * 1.0E-9F, 0.1F);
            lastNanos = now;
            phase = (phase + dt * (0.25 + CustomWorld.windSpeed() * 1.5)) % 3600.0;
            MemoryStack stack = MemoryStack.stackPush();

            try {
               ByteBuffer data = Std140Builder.onStack(stack, UNIFORM_SIZE)
                  .putVec4(
                     (float)phase, CustomWorld.windGrassStrength() * 2.0F, CustomWorld.windLeavesStrength() * 2.0F, CustomWorld.windGusts() ? 0.04F : 0.0F
                  )
                  .get();
               RenderSystem.getDevice().createCommandEncoder().writeToBuffer(uniformBuffer.slice(), data);
            } catch (Throwable localThrowable) {
               if (stack != null) {
                  try {
                     stack.close();
                  } catch (Throwable throwable2) {
                     localThrowable.addSuppressed(throwable2);
                  }
               }

               throw localThrowable;
            }

            if (stack != null) {
               stack.close();
            }

            active = true;
         } catch (Throwable throwable) {
            disabled = true;
            active = false;
            throwable.printStackTrace();
         }
      } else {
         active = false;
         lastNanos = 0L;
      }
   }

   public static RenderPipeline substitute(RenderPipeline original) {
      if (!active || uniformBuffer == null || uniformBuffer.isClosed()) {
         return original;
      } else if (original == RenderPipelines.SOLID_TERRAIN && solidPipeline != null) {
         return solidPipeline;
      } else {
         return original == RenderPipelines.CUTOUT_TERRAIN && cutoutPipeline != null ? cutoutPipeline : original;
      }
   }

   public static void bindParams(RenderPass pass) {
      if (active && uniformBuffer != null && !uniformBuffer.isClosed()) {
         pass.setUniform("WaveParams", uniformBuffer);
      }
   }

   public static void init() {
      if (solidPipeline == null) {
         solidPipeline = IRenderPipelines.templar$register(
            RenderPipeline.builder(new Snippet[]{IRenderPipelines.templar$terrainSnippet()})
               .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/wave_solid_terrain"))
               .withVertexShader(SHADER)
               .withBindGroupLayout(BindGroupLayout.builder().withUniform("WaveParams", UniformType.UNIFORM_BUFFER).build())
               .build()
         );
         cutoutPipeline = IRenderPipelines.templar$register(
            RenderPipeline.builder(new Snippet[]{IRenderPipelines.templar$terrainSnippet()})
               .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/wave_cutout_terrain"))
               .withVertexShader(SHADER)
               .withBindGroupLayout(BindGroupLayout.builder().withUniform("WaveParams", UniformType.UNIFORM_BUFFER).build())
               .withShaderDefine("ALPHA_CUTOUT", 0.5F)
               .build()
         );
      }

      if (uniformBuffer == null || uniformBuffer.isClosed()) {
         uniformBuffer = RenderSystem.getDevice().createBuffer(() -> "Templar wind wave params", 136, UNIFORM_SIZE);
      }
   }
}
