package tech.templar.render.ambience.autumn;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Vanilla particle shading and real lightmap UVs, drawn after the world's translucent pass. */
public final class AutumnLeafBatch implements AutoCloseable {
   private static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/autumn_leaf");
   private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder()
      .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/autumn_leaf"))
      .withVertexShader(SHADER).withFragmentShader(SHADER)
      .withBindGroupLayout(BindGroupLayout.builder().withSampler("Sampler0").withSampler("Sampler2")
         .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER).withUniform("Projection", UniformType.UNIFORM_BUFFER)
         .withUniform("Fog", UniformType.UNIFORM_BUFFER).build())
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false).withVertexBinding(0, DefaultVertexFormat.PARTICLE)
      .withPrimitiveTopology(PrimitiveTopology.QUADS).build());
   private ByteBufferBuilder bytes;
   private BufferBuilder builder;
   private Identifier atlas;

   public void begin() {
      if (this.bytes == null) this.bytes = new ByteBufferBuilder(5000 * 4 * 28);
      this.builder = new BufferBuilder(this.bytes, PrimitiveTopology.QUADS, DefaultVertexFormat.PARTICLE);
      this.atlas = null;
   }

   public void quad(Vec3 center, Vector3f a, Vector3f b, TextureAtlasSprite sprite, int color, int light, int cropSeed) {
      if (this.atlas != null && !this.atlas.equals(sprite.atlasLocation())) {
         this.flush();
         this.begin();
      }
      this.atlas = sprite.atlasLocation();
      float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
      if (cropSeed >= 0) {
         float u = (cropSeed * 0.61803399F) % 0.75F, v = (cropSeed * 0.38196601F) % 0.75F;
         u0 = sprite.getU(u); u1 = sprite.getU(u + 0.25F);
         v0 = sprite.getV(v); v1 = sprite.getV(v + 0.25F);
      }
      this.vertex(center, -a.x + b.x, -a.y + b.y, -a.z + b.z, u0, v0, color, light);
      this.vertex(center, a.x + b.x, a.y + b.y, a.z + b.z, u1, v0, color, light);
      this.vertex(center, a.x - b.x, a.y - b.y, a.z - b.z, u1, v1, color, light);
      this.vertex(center, -a.x - b.x, -a.y - b.y, -a.z - b.z, u0, v1, color, light);
   }

   private void vertex(Vec3 center, float x, float y, float z, float u, float v, int color, int light) {
      this.builder.addVertex((float)center.x + x, (float)center.y + y, (float)center.z + z)
         .setUv(u, v).setColor(color).setLight(light);
   }

   public void flush() {
      if (this.builder == null) return;
      MeshData mesh = this.builder.build();
      this.builder = null;
      if (mesh == null) return;
      try (mesh) {
         Minecraft mc = Minecraft.getInstance();
         RenderTarget target = mc.gameRenderer.mainRenderTarget();
         if (target == null || this.atlas == null) return;
         var encoder = RenderSystem.getDevice().createCommandEncoder();
         GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(mesh.vertexBuffer(), 4L, GpuBuffer.USAGE_VERTEX);
         GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(
            new Matrix4f(RenderSystem.getModelViewStack()), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
         var indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
         int count = mesh.drawState().indexCount();
         GpuBuffer indexBuffer = indices.getBuffer(count);
         try (RenderPass pass = encoder.createRenderPass(() -> "templar/autumn_leaves", target.getColorTextureView(),
            Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
            pass.setPipeline(PIPELINE);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.bindTexture("Sampler0", mc.getTextureManager().getTexture(this.atlas).getTextureView(),
               RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
            pass.bindTexture("Sampler2", mc.gameRenderer.lightmap(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.setVertexBuffer(0, vertices);
            pass.setIndexBuffer(indexBuffer, indices.type());
            pass.drawIndexed(count, 1, 0, 0, 0);
         }
      }
   }

   @Override
   public void close() {
      this.builder = null;
      if (this.bytes != null) this.bytes.close();
      this.bytes = null;
   }
}
