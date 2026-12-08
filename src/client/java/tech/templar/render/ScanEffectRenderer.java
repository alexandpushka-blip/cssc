package tech.templar.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import tech.templar.base.mixins.ILivingEntityRenderer;

/** A scan on the target's visible, texture-masked surface, without exterior glow geometry. */
public final class ScanEffectRenderer implements AutoCloseable {
   private static final int MAX_VERTICES = ModelMeshCapture.MAX_VERTICES;
   private static final int VERTEX_STRIDE = 20;
   private static final int UNIFORM_SIZE = 32;
   private static final Identifier SHADER = Identifier.fromNamespaceAndPath("templar", "core/target_scan");
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new RenderPipeline.Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/target_scan"))
         .withVertexShader(SHADER)
          .withFragmentShader(SHADER)
          .withBindGroupLayout(BindGroupLayout.builder()
             .withSampler("Sampler0")
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withUniform("ScanData", UniformType.UNIFORM_BUFFER)
            .build())
          // Resolve the closest surface once; overlapping skin, armor and trim must not add brightness.
          .withColorTargetState(new ColorTargetState(Optional.empty(), GpuFormat.RGBA8_UNORM, 15))
          .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true, 0.0F, 8.0F))
          .withCull(false)
          .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
         .withPrimitiveTopology(PrimitiveTopology.QUADS)
         .build()
   );
   private static final Identifier COMPOSITE_SHADER = Identifier.fromNamespaceAndPath("templar", "core/target_scan_composite");
   private static final RenderPipeline COMPOSITE_PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(new RenderPipeline.Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("templar", "pipeline/target_scan_composite"))
         .withVertexShader(COMPOSITE_SHADER)
         .withFragmentShader(COMPOSITE_SHADER)
         .withBindGroupLayout(BindGroupLayout.builder().withSampler("ScanSampler").build())
         .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE)))
         .withDepthStencilState(Optional.empty())
         .withCull(false)
         .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
         .build()
   );

   private final CaptureVertexConsumer capture = new CaptureVertexConsumer();
   private final PoseStack pose = new PoseStack();
   private final List<Surface> surfaces = new ArrayList<>();
   private final SubmitNodeCollection armorNodes = new SubmitNodeCollection() {
      @Override
      public <S> void submitModel(Model<? super S> model, S state, PoseStack armorPose, RenderType renderType,
                                 int light, int overlay, int tint, TextureAtlasSprite sprite, int outline,
                                 ModelFeatureRenderer.CrumblingOverlay crumbling) {
         // Glint has no silhouette of its own. Keep every real layer's alpha mask, including trim.
         if (renderType == RenderTypes.armorEntityGlint()) return;
         PreparedRenderType.Texture texture = renderType.prepare().textures().stream()
            .filter(binding -> "Sampler0".equals(binding.name())).findFirst().orElse(null);
         if (texture == null) return;
         model.setupAnim(state);
         int first = ScanEffectRenderer.this.capture.vertexCount();
         model.renderToBuffer(armorPose, sprite == null ? ScanEffectRenderer.this.capture : sprite.wrap(ScanEffectRenderer.this.capture),
            light, OverlayTexture.NO_OVERLAY, -1);
         ScanEffectRenderer.this.addSurface(first, texture);
      }
   };
   private final SubmitNodeStorage armorCollector = new SubmitNodeStorage() {
      @Override
      public SubmitNodeCollection order(int order) {
         return ScanEffectRenderer.this.armorNodes;
      }
   };
   private ByteBuffer staging;
   private TextureTarget scanTarget;

   public void render(LivingEntity entity, Vec3 position, float partialTick, float visibility, int color) {
      Minecraft mc = Minecraft.getInstance();
      RenderTarget target = mc.gameRenderer.mainRenderTarget();
      if (visibility <= 0.005F || target == null || target.getDepthTextureView() == null || mc.level == null
         || target.width <= 0 || target.height <= 0) return;
      if (!this.captureModel(entity, partialTick)) return;

      int vertexCount = this.capture.vertexCount() / 4 * 4;
      if (vertexCount == 0) return;
      if (this.staging == null) this.staging = MemoryUtil.memAlloc(MAX_VERTICES * VERTEX_STRIDE);
      this.staging.clear();
      float[] positions = this.capture.positions.elements();
      float[] uvs = this.capture.uvs.elements();
      float minY = Float.POSITIVE_INFINITY;
      float maxY = Float.NEGATIVE_INFINITY;
      for (int i = 0; i < vertexCount; i++) {
         int offset = i * 3;
         float y = positions[offset + 1];
         minY = Math.min(minY, y);
         maxY = Math.max(maxY, y);
         this.staging.putFloat(positions[offset]).putFloat(y).putFloat(positions[offset + 2])
            .putFloat(uvs[i * 2]).putFloat(uvs[i * 2 + 1]);
      }
      this.staging.flip();

      // Keep the front on the model even when it reverses at the feet or head.
      double seconds = (System.nanoTime() % 64_000_000_000L) / 1.0E9;
      double phase = seconds * Math.PI;
      float velocity = (float)Math.sin(phase);
      float modelHeight = Math.max(maxY - minY, 0.01F);
      float inset = Math.min(modelHeight * 0.01F, 0.01F);
      float height = minY + inset + (modelHeight - inset * 2.0F) * (float)((1.0 - Math.cos(phase)) * 0.5);
      float direction = velocity >= 0.0F ? 1.0F : -1.0F;
      float trailLength = modelHeight * (0.07F + 0.20F * Math.abs(velocity));
      Vec3 camera = mc.gameRenderer.mainCamera().position();
      CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
      this.ensureTarget(target.width, target.height);
      // Keep the world's depth intact, while skin/armor layers occlude each other in the scan target.
      encoder.copyTextureToTexture(target.getDepthTexture(), this.scanTarget.getDepthTexture(),
         0, 0, 0, 0, 0, target.width, target.height);
      GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(this.staging, 4L, GpuBuffer.USAGE_VERTEX);
      GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(
         new Matrix4f(RenderSystem.getModelViewStack()), new Vector4f(1.0F),
         new Vector3f((float)(position.x - camera.x), (float)(position.y - camera.y), (float)(position.z - camera.z)),
         new Matrix4f()
      );

      try (MemoryStack stack = MemoryStack.stackPush()) {
         ByteBuffer data = stack.malloc(UNIFORM_SIZE);
         data.putFloat((float)seconds).putFloat(height).putFloat(direction).putFloat(trailLength);
         data.putFloat((color >> 16 & 255) / 255.0F).putFloat((color >> 8 & 255) / 255.0F)
            .putFloat((color & 255) / 255.0F).putFloat(Math.clamp(visibility, 0.0F, 1.0F) * 0.82F);
         data.flip();
         GpuBufferSlice uniforms = encoder.transientMemory().uploadGpu(
            data, RenderSystem.getDevice().getDeviceInfo().limits().minUniformOffsetAlignment(), GpuBuffer.USAGE_UNIFORM
         );
         int indexCount = vertexCount / 4 * 6;
         AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
         GpuBuffer indexBuffer = indices.getBuffer(indexCount);
         try (RenderPass pass = encoder.createRenderPass(
             () -> "templar/target_scan", this.scanTarget.getColorTextureView(), Optional.of(new Vector4f(0.0F)),
             this.scanTarget.getDepthTextureView(), OptionalDouble.empty()
         )) {
            pass.setPipeline(PIPELINE);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setUniform("ScanData", uniforms);
            pass.setVertexBuffer(0, vertices);
            pass.setIndexBuffer(indexBuffer, indices.type());
             for (Surface surface : this.surfaces) {
                pass.bindTexture("Sampler0", surface.texture.textureView(), surface.texture.sampler());
                pass.drawIndexed(surface.vertexCount / 4 * 6, 1, surface.firstVertex / 4 * 6, 0, 0);
             }
          }
          try (RenderPass pass = encoder.createRenderPass(
             () -> "templar/target_scan_composite", target.getColorTextureView(), Optional.empty()
          )) {
             pass.setPipeline(COMPOSITE_PIPELINE);
             pass.bindTexture("ScanSampler", this.scanTarget.getColorTextureView(),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
             pass.draw(3, 1, 0, 0);
          }
         }
   }

   @SuppressWarnings({"rawtypes", "unchecked"})
   private boolean captureModel(LivingEntity entity, float partialTick) {
      this.surfaces.clear();
      Minecraft mc = Minecraft.getInstance();
      if (!(mc.getEntityRenderDispatcher().getRenderer(entity) instanceof LivingEntityRenderer renderer)
         || !(mc.getEntityRenderDispatcher().extractEntity(entity, partialTick) instanceof LivingEntityRenderState state)) return false;
      EntityModel model = renderer.getModel();
      ILivingEntityRenderer transforms = (ILivingEntityRenderer)renderer;
      this.pose.setIdentity();
      Vec3 offset = renderer.getRenderOffset(state);
      this.pose.translate(offset.x, offset.y, offset.z);
      // Match the real renderer, including Hit Effect, sleeping, flight, crouching and mob-specific scale.
      HitEffectRenderer.applyBodyTransform(state, this.pose);
      if (state.hasPose(Pose.SLEEPING)) {
         Direction bed = state.bedOrientation;
         if (bed != null) {
            float eyeOffset = state.eyeHeight - 0.1F;
            this.pose.translate(-bed.getStepX() * eyeOffset, 0.0F, -bed.getStepZ() * eyeOffset);
         }
      }
      this.pose.scale(state.scale, state.scale, state.scale);
      transforms.templar$setupRotations(state, this.pose, state.bodyRot, state.scale);
      this.pose.scale(-1.0F, -1.0F, 1.0F);
      transforms.templar$scale(state, this.pose);
      this.pose.translate(0.0F, -1.501F, 0.0F);
      model.setupAnim(state);
      this.capture.reset(MAX_VERTICES, null);
      model.renderToBuffer(this.pose, this.capture, 15728880, OverlayTexture.NO_OVERLAY, -1);
      AbstractTexture skin = mc.getTextureManager().getTexture(renderer.getTextureLocation(state));
      this.addSurface(0, new PreparedRenderType.Texture("Sampler0", skin.getTextureView(), skin.getSampler()));
      if (state instanceof HumanoidRenderState humanoid) {
         // Ask the target's own armor layer for the equipped shells, including baby/slim variants.
         for (RenderLayer<?, ?> layer : transforms.templar$getLayers()) {
            if (layer instanceof HumanoidArmorLayer armorLayer) {
               armorLayer.submit(this.pose, this.armorCollector, 15728880, humanoid, humanoid.yRot, humanoid.xRot);
            }
          }
      }
      return this.capture.vertexCount() >= 4;
   }

   private void addSurface(int firstVertex, PreparedRenderType.Texture texture) {
      int count = (this.capture.vertexCount() - firstVertex) / 4 * 4;
      if (count > 0) this.surfaces.add(new Surface(firstVertex, count, texture));
   }

   private void ensureTarget(int width, int height) {
      if (this.scanTarget == null) {
         this.scanTarget = new TextureTarget("Templar target scan", width, height, true, GpuFormat.RGBA8_UNORM);
      } else if (this.scanTarget.width != width || this.scanTarget.height != height) {
         this.scanTarget.resize(width, height);
      }
   }

   private record Surface(int firstVertex, int vertexCount, PreparedRenderType.Texture texture) {
   }

   @Override
   public void close() {
      if (this.staging != null) {
         MemoryUtil.memFree(this.staging);
         this.staging = null;
      }
      this.capture.reset(MAX_VERTICES, null);
      this.surfaces.clear();
      if (this.scanTarget != null) {
         this.scanTarget.destroyBuffers();
         this.scanTarget = null;
      }
   }
}
