package tech.templar.render.ambience;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Resident chunk buffers: unchanged snow costs no CPU tessellation or vertex upload per frame. */
public final class SnowSurfaceRenderer implements AutoCloseable {
   private static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/snow_cover");
   private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder()
      .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/snow_cover"))
      .withVertexShader(SHADER).withFragmentShader(SHADER)
      .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler2")
         .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER).withUniform("Projection", UniformType.UNIFORM_BUFFER)
         .withUniform("Fog", UniformType.UNIFORM_BUFFER).build())
      .withColorTargetState(ColorTargetState.DEFAULT)
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
      .withCull(false).withVertexBinding(0, DefaultVertexFormat.PARTICLE)
      .withPrimitiveTopology(PrimitiveTopology.TRIANGLES).build());
   private ByteBufferBuilder bytes;

   public static final class Mesh implements AutoCloseable {
      final int x, z, count;
      final GpuBuffer vertices;
      Mesh(int x, int z, int count, GpuBuffer vertices) {
         this.x = x; this.z = z; this.count = count; this.vertices = vertices;
      }
      @Override public void close() { vertices.close(); }
   }

   public Mesh upload(int x, int z, Consumer<BufferBuilder> emit) {
      if (bytes == null) bytes = new ByteBufferBuilder(256 * 18 * 28);
      BufferBuilder builder = new BufferBuilder(bytes, PrimitiveTopology.TRIANGLES, DefaultVertexFormat.PARTICLE);
      emit.accept(builder);
      MeshData data = builder.build();
      if (data == null) return null;
      try (data) {
         GpuBuffer buffer = RenderSystem.getDevice().createBuffer(() -> "Templar snow chunk",
            GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, data.vertexBuffer().remaining());
         RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(), data.vertexBuffer());
         return new Mesh(x, z, data.drawState().vertexCount(), buffer);
      }
   }

   public void draw(List<Mesh> meshes, Vec3 camera) {
      if (meshes.isEmpty()) return;
      Minecraft mc = Minecraft.getInstance();
      var target = mc.gameRenderer.mainRenderTarget();
      if (target == null || target.getDepthTextureView() == null) return;
      Matrix4f view = new Matrix4f(RenderSystem.getModelViewStack());
      try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "templar/snow_cover",
         target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
         pass.setPipeline(PIPELINE);
         RenderSystem.bindDefaultUniforms(pass);
         pass.bindTexture("Sampler2", mc.gameRenderer.lightmap(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         for (Mesh mesh : meshes) {
            var transform = RenderSystem.getDynamicUniforms().writeTransform(view, new Vector4f(1.0F),
               new Vector3f((float)(mesh.x - camera.x), (float)-camera.y, (float)(mesh.z - camera.z)), new Matrix4f());
            pass.setUniform("DynamicTransforms", transform);
            pass.setVertexBuffer(0, mesh.vertices.slice());
            pass.draw(mesh.count, 1, 0, 0);
         }
      }
   }

   @Override public void close() {
      if (bytes != null) bytes.close();
      bytes = null;
   }
}
