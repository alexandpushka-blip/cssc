package tech.templar.util.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Optional;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class GpuBufferSet implements AutoCloseable {
   public GpuBuffer params;
   public GpuBuffer vertices;

   public void ensure(String label, int size) {
      if (this.params == null || this.params.isClosed()) {
         this.params = RenderSystem.getDevice().createBuffer(() -> label + " parameters", 136, size);
      }
   }

   public static RenderPipeline pipeline(String name, String uniform, boolean premultiplied, String... samplers) {
      Builder builder = RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/" + name))
         .withVertexShader(Identifier.fromNamespaceAndPath("templar", "core/world_effect"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("templar", "core/" + name))
         .withBindGroupLayout(BindGroupLayout.builder().withUniform(uniform, UniformType.UNIFORM_BUFFER).build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ONE, premultiplied ? BlendFactor.ONE_MINUS_SRC_ALPHA : BlendFactor.ZERO)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES);

      for (String sampler : samplers) {
         builder.withBindGroupLayout(BindGroupLayout.builder().withSampler(sampler).build());
      }

      return RenderPipelines.register(builder.build());
   }

   public static float clamp(float value, float min, float max) {
      return Float.isFinite(value) ? Math.clamp(value, min, max) : min;
   }

   @Override
   public void close() {
      if (this.params != null) {
         this.params.close();
         this.params = null;
      }

      if (this.vertices != null) {
         this.vertices.close();
         this.vertices = null;
      }
   }
}
